package com.aerolinea.services;

import com.aerolinea.config.Database;
import com.aerolinea.models.*;
import com.aerolinea.repositories.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AirlineService {
    private final AirportRepository airportRepository = new AirportRepository();
    private final FlightRepository flightRepository = new FlightRepository();
    private final ReservationRepository reservationRepository = new ReservationRepository();
    private final SearchAuditRepository searchAuditRepository = new SearchAuditRepository();
    private final PartnerRepository partnerRepository = new PartnerRepository();
    private final NotificationRepository notificationRepository = new NotificationRepository();
    private final HotelTokenRepository hotelTokenRepository = new HotelTokenRepository();
    private final PartnerCallbackRepository partnerCallbackRepository = new PartnerCallbackRepository();

    public List<AirportDto> getAirports() throws Exception {
        try (Connection cn = Database.getConnection()) {
            return airportRepository.findAll(cn);
        }
    }

    public List<FlightDto> searchFlights(FlightSearchRequest request) throws Exception {
        validateSearch(request);
        try (Connection cn = Database.getConnection()) {
            List<FlightDto> flights = flightRepository.search(cn, request);
            String source = normalizeSource(request.source);
            searchAuditRepository.tryInsert(cn, request, source, flights.size());
            return flights;
        }
    }

    public List<FlightDto> searchFlightsForPartner(FlightSearchRequest request, PartnerDto partner) throws Exception {
        validateSearch(request);
        if (partner == null) throw new IllegalArgumentException("Cliente empresarial no autenticado.");

        request.source = "INTEGRATION";
        request.agencyCode = partner.partnerCode;

        try (Connection cn = Database.getConnection()) {
            List<FlightDto> flights = flightRepository.search(cn, request);
            for (FlightDto flight : flights) {
                flight.price = applyDiscount(flight.price, partner.discountPercent);
            }
            searchAuditRepository.tryInsert(cn, request, "INTEGRATION", flights.size());
            return flights;
        }
    }

    public FlightDto getFlight(int id) throws Exception {
        try (Connection cn = Database.getConnection()) {
            FlightDto flight = flightRepository.findById(cn, id);
            if (flight == null) throw new NotFoundException("Vuelo no encontrado.");
            return flight;
        }
    }

    public ReservationResponse createReservation(ReservationRequest request) throws Exception {
        return createReservationInternal(request, null);
    }

    public ReservationResponse createReservationForPartner(ReservationRequest request, PartnerDto partner) throws Exception {
        if (partner == null) throw new IllegalArgumentException("Cliente empresarial no autenticado.");
        request.partnerCode = partner.partnerCode;
        return createReservationInternal(request, partner);
    }

    private ReservationResponse createReservationInternal(ReservationRequest request, PartnerDto authenticatedPartner) throws Exception {
        validateReservation(request);
        validateCheckout(request);

        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                FlightRepository.FlightInventory flight = flightRepository.findInventoryForUpdate(cn, request.flightId);

                if (flight == null) throw new IllegalArgumentException("Vuelo no encontrado o inactivo.");
                if (flight.availableSeats() < request.passengers) throw new IllegalArgumentException("No hay asientos disponibles suficientes.");

                PartnerDto partner = authenticatedPartner;
                if (partner == null && request.partnerCode != null && !request.partnerCode.isBlank()) {
                    partner = partnerRepository.findByCode(cn, request.partnerCode);
                }

                BigDecimal discount = partner != null && partner.discountPercent != null ? partner.discountPercent : BigDecimal.ZERO;
                BigDecimal unitPrice = applyDiscount(flight.price, discount);
                BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(request.passengers)).setScale(2, RoundingMode.HALF_UP);
                String code = generateReservationCode();

                reservationRepository.insert(cn, code, request, total, discount);
                flightRepository.increaseReservedSeats(cn, request.flightId, request.passengers);
                notificationRepository.insert(cn, "RESERVATION", request.email, "Reserva de vuelo confirmada", "Su reserva " + code + " fue confirmada por AeroLink Airlines.", code);

                cn.commit();
                return reservationRepository.buildResponse(code, "CONFIRMED", total, request.passengers, flight.flightCode);
            } catch (Exception ex) {
                cn.rollback();
                throw ex;
            }
        }
    }

    public ReservationDetailDto getReservation(String code) throws Exception {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Debe enviar código de reserva.");
        try (Connection cn = Database.getConnection()) {
            ReservationDetailDto reservation = reservationRepository.findByCode(cn, code);
            if (reservation == null) throw new NotFoundException("Reserva no encontrada.");
            return reservation;
        }
    }

    public CancelReservationResponse cancelReservation(String code) throws Exception {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Debe enviar código de reserva.");

        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                ReservationRepository.ReservationForCancel reservation = reservationRepository.findForCancel(cn, code);
                if (reservation == null) throw new NotFoundException("Reserva no encontrada.");

                if (reservation.status != null && reservation.status.startsWith("CANCELED")) {
                    cn.commit();
                    return reservationRepository.buildCancelResponse(code, reservation.status, reservation.status, 0);
                }

                reservationRepository.markCanceled(cn, code);
                flightRepository.decreaseReservedSeats(cn, reservation.flightId, reservation.passengers);
                notificationRepository.insert(cn, "CANCEL_RESERVATION", null, "Reserva cancelada", "La reserva " + code + " fue cancelada y el inventario fue liberado.", code);
                cn.commit();

                return reservationRepository.buildCancelResponse(code, reservation.status, "CANCELED", reservation.passengers);
            } catch (Exception ex) {
                cn.rollback();
                throw ex;
            }
        }
    }

    public List<FlightDto> listFlights() throws Exception {
        try (Connection cn = Database.getConnection()) {
            return flightRepository.findAll(cn, true);
        }
    }

    public List<FlightDto> listFlightsAdmin() throws Exception {
        try (Connection cn = Database.getConnection()) {
            return flightRepository.findAll(cn, false);
        }
    }

    public FlightDto createFlight(AdminFlightRequest request) throws Exception {
        validateAdminFlight(request);
        try (Connection cn = Database.getConnection()) {
            return flightRepository.create(cn, request);
        }
    }

    public void updateFlight(int id, AdminFlightRequest request) throws Exception {
        validateAdminFlight(request);
        try (Connection cn = Database.getConnection()) {
            flightRepository.update(cn, id, request);
        }
    }

    public void deactivateFlight(int id) throws Exception {
        try (Connection cn = Database.getConnection()) {
            flightRepository.deactivate(cn, id);
        }
    }

    public void reactivateFlight(int id) throws Exception {
        try (Connection cn = Database.getConnection()) {
            flightRepository.reactivate(cn, id);
        }
    }

    public Map<String, Object> cancelFlightByAirline(int id, FlightCancelRequest request) throws Exception {
        if (request == null || isBlank(request.reason)) throw new IllegalArgumentException("Debe indicar motivo de cancelación del vuelo.");
        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                FlightDto flight = flightRepository.findById(cn, id);
                if (flight == null) throw new NotFoundException("Vuelo no encontrado.");

                int affected = flightRepository.countConfirmedReservationsByFlight(cn, id);
                int canceledReservations = reservationRepository.markConfirmedByFlightCanceledByAirline(cn, id);
                flightRepository.cancelByAirline(cn, id, request.reason);
                flightRepository.clearReservedSeats(cn, id);
                flightRepository.insertCancellationAudit(cn, id, flight.flightCode, request.reason, affected);
                notificationRepository.insert(cn, "CANCEL_FLIGHT", null, "Vuelo cancelado por aerolínea", "El vuelo " + flight.flightCode + " fue cancelado. Motivo: " + request.reason, flight.flightCode);
                String callbackPayload = "{\"flightCode\":\"" + flight.flightCode + "\",\"reason\":\"" + request.reason.replace("\"", "'") + "\",\"affectedReservations\":" + canceledReservations + "}";
                partnerCallbackRepository.logForPartners(cn, partnerRepository.findAll(cn), "FLIGHT_CANCELED", flight.flightCode, callbackPayload);

                cn.commit();
                return Map.of(
                    "message", "Vuelo cancelado por la aerolínea.",
                    "flightCode", flight.flightCode,
                    "reason", request.reason,
                    "affectedReservations", canceledReservations
                );
            } catch (Exception ex) {
                cn.rollback();
                throw ex;
            }
        }
    }

    public List<PartnerDto> listPartners() throws Exception {
        try (Connection cn = Database.getConnection()) {
            return partnerRepository.findAll(cn);
        }
    }

    public PartnerDto createPartner(PartnerRequest request) throws Exception {
        validatePartner(request);
        try (Connection cn = Database.getConnection()) {
            return partnerRepository.create(cn, request);
        }
    }

    public void updatePartner(int id, PartnerRequest request) throws Exception {
        validatePartner(request);
        try (Connection cn = Database.getConnection()) {
            partnerRepository.update(cn, id, request);
        }
    }

    public void deactivatePartner(int id) throws Exception {
        try (Connection cn = Database.getConnection()) {
            partnerRepository.deactivate(cn, id);
        }
    }

    public PartnerDto authenticatePartner(String apiKey) throws Exception {
        if (apiKey == null || apiKey.isBlank()) throw new UnauthorizedException("Debe enviar X-Api-Key.");
        try (Connection cn = Database.getConnection()) {
            PartnerDto partner = partnerRepository.findByApiKey(cn, apiKey);
            if (partner == null) throw new UnauthorizedException("X-Api-Key no válida o partner inactivo.");
            return partner;
        }
    }

    public HotelTokenResponse createHotelToken(String reservationCode) throws Exception {
        ReservationDetailDto reservation = getReservation(reservationCode);
        String token = "HOTEL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        try (Connection cn = Database.getConnection()) {
            hotelTokenRepository.insert(cn, token, reservationCode, null, reservation.passengers, new BigDecimal("10"));
        }
        HotelTokenResponse response = new HotelTokenResponse();
        response.token = token;
        response.reservationCode = reservationCode;
        response.hotelUrl = "http://localhost:5127/partner-flights?flightReservationCode=" + reservationCode + "&token=" + token;
        response.message = "Token de descuento para hotel aliado generado.";
        return response;
    }

    public HotelTokenResponse validateHotelToken(String token) throws Exception {
        if (token == null || token.isBlank()) throw new IllegalArgumentException("Debe enviar token de hotel.");
        try (Connection cn = Database.getConnection()) {
            HotelTokenResponse response = hotelTokenRepository.findByToken(cn, token);
            if (response == null) throw new NotFoundException("Token de hotel no encontrado o inactivo.");
            return response;
        }
    }

    private void validateSearch(FlightSearchRequest request) {
        if (request == null) throw new IllegalArgumentException("Debe enviar los parámetros de búsqueda.");
        if (isBlank(request.originCode)) throw new IllegalArgumentException("Debe enviar origen.");
        if (isBlank(request.destinationCode)) throw new IllegalArgumentException("Debe enviar destino.");
        if (isBlank(request.departureDate)) throw new IllegalArgumentException("Debe enviar fecha de salida.");
        if (isBlank(request.seatType)) throw new IllegalArgumentException("Debe enviar tipo de asiento.");
        if (request.passengers <= 0) throw new IllegalArgumentException("Pasajeros debe ser mayor a 0.");
        if (request.minPrice != null && request.maxPrice != null && request.minPrice.compareTo(request.maxPrice) > 0) {
            throw new IllegalArgumentException("El precio mínimo no puede ser mayor al máximo.");
        }
    }

    private void validateReservation(ReservationRequest request) {
        if (request == null) throw new IllegalArgumentException("Debe enviar datos de reserva.");
        if (request.flightId <= 0) throw new IllegalArgumentException("Debe seleccionar un vuelo válido.");
        if (request.passengers <= 0) throw new IllegalArgumentException("Pasajeros debe ser mayor a 0.");
        if (isBlank(request.firstName)) throw new IllegalArgumentException("Debe ingresar nombres.");
        if (isBlank(request.lastName)) throw new IllegalArgumentException("Debe ingresar apellidos.");
        if (isBlank(request.email)) throw new IllegalArgumentException("Debe ingresar correo.");
        if (isBlank(request.dateOfBirth)) throw new IllegalArgumentException("Debe ingresar fecha de nacimiento.");
        if (isBlank(request.nationality)) throw new IllegalArgumentException("Debe ingresar nacionalidad.");
    }

    private void validateCheckout(ReservationRequest request) {
        if (isBlank(request.cardHolderName)) throw new IllegalArgumentException("Debe ingresar nombre del tarjetahabiente.");
        if (isBlank(request.billingAddress)) throw new IllegalArgumentException("Debe ingresar dirección de cobro.");
        if (isBlank(request.cardNumber)) throw new IllegalArgumentException("Debe ingresar número de tarjeta.");
        if (isBlank(request.cvv) || request.cvv.length() < 3) throw new IllegalArgumentException("CVV inválido.");
        String digits = request.cardNumber.replaceAll("\\D", "");
        if (digits.length() < 13 || digits.length() > 19) throw new IllegalArgumentException("Número de tarjeta inválido.");
    }

    private void validateAdminFlight(AdminFlightRequest request) {
        if (request == null) throw new IllegalArgumentException("Debe enviar datos del vuelo.");
        if (isBlank(request.flightCode)) throw new IllegalArgumentException("Debe enviar código de vuelo.");
        if (isBlank(request.originCode)) throw new IllegalArgumentException("Debe enviar origen.");
        if (isBlank(request.destinationCode)) throw new IllegalArgumentException("Debe enviar destino.");
        if (isBlank(request.departureTime)) throw new IllegalArgumentException("Debe enviar salida en formato yyyy-MM-dd HH:mm:ss.");
        if (isBlank(request.arrivalTime)) throw new IllegalArgumentException("Debe enviar llegada en formato yyyy-MM-dd HH:mm:ss.");
        if (isBlank(request.seatType)) throw new IllegalArgumentException("Debe enviar tipo de asiento.");
        if (isBlank(request.flightType)) throw new IllegalArgumentException("Debe enviar tipo de vuelo.");
        if (request.price == null || request.price.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Precio inválido.");
        if (request.totalSeats <= 0) throw new IllegalArgumentException("Debe enviar asientos totales.");
        if (request.reservedSeats < 0) throw new IllegalArgumentException("Asientos reservados no puede ser negativo.");
        if (request.reservedSeats > request.totalSeats) throw new IllegalArgumentException("Reservados no puede exceder total.");
    }

    private void validatePartner(PartnerRequest request) {
        if (request == null) throw new IllegalArgumentException("Debe enviar datos del partner.");
        if (isBlank(request.partnerCode)) throw new IllegalArgumentException("Debe enviar código del partner.");
        if (isBlank(request.name)) throw new IllegalArgumentException("Debe enviar nombre del partner.");
        if (isBlank(request.apiKey)) throw new IllegalArgumentException("Debe enviar API Key.");
        if (request.discountPercent == null || request.discountPercent.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Descuento inválido.");
        }
    }

    private BigDecimal applyDiscount(BigDecimal price, BigDecimal discountPercent) {
        if (discountPercent == null || discountPercent.compareTo(BigDecimal.ZERO) <= 0) return price;
        BigDecimal factor = BigDecimal.ONE.subtract(discountPercent.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP));
        return price.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    private String generateReservationCode() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String random = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "F-" + date + "-" + random;
    }

    private String normalizeSource(String source) {
        if (source == null || source.isBlank()) return "WEB";
        return source.trim().toUpperCase();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static class NotFoundException extends Exception {
        public NotFoundException(String message) { super(message); }
    }

    public static class UnauthorizedException extends Exception {
        public UnauthorizedException(String message) { super(message); }
    }
}
