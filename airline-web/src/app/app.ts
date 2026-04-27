import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { timeout } from 'rxjs';

interface Airport { id: number; code: string; city: string; country: string; }
interface Dashboard { totalSearches: number; webSearches: number; integrationSearches: number; totalReservations: number; confirmedReservations: number; canceledReservations: number; }
interface Flight {
  id: number; flightCode: string; originCode: string; originCity: string; destinationCode: string; destinationCity: string;
  departureTime: string; arrivalTime: string; seatType: string; flightType: string; scaleCity: string | null;
  price: number; availableSeats: number; totalSeats: number; reservedSeats: number; active: boolean;
  ratingAverage: number; baggageInfo: string; aircraft: string; gate: string; cancelReason: string | null;
}
interface ReservationResponse { reservationCode: string; status: string; totalAmount: number; passengers: number; flightCode: string; }
interface ReservationDetail { reservationCode: string; firstName: string; lastName: string; email: string; passengers: number; totalAmount: number; status: string; createdAt: string; flightCode: string; originCity: string; destinationCity: string; departureTime: string; arrivalTime: string; }
interface UserDto { id: number; email: string; firstName: string; lastName: string; age: number; country: string; passportNumber: string; role: string; active: boolean; createdAt: string; }
interface LoginResponse { token: string; user: UserDto; }
interface FlightReview { id: number; flightId: number; parentId: number | null; userName: string; email: string; rating: number | null; commentText: string; createdAt: string; }
interface NotificationDto { id: number; notificationType: string; recipientEmail: string | null; subject: string; body: string; relatedCode: string | null; createdAt: string; sentStatus: string; }
interface PartnerDto { id: number; partnerCode: string; name: string; apiKey: string; discountPercent: number; contactEmail: string; callbackUrl: string | null; active: boolean; }


@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  private http = inject(HttpClient);
  private cdr = inject(ChangeDetectorRef);
  private readonly apiBase = 'http://localhost:7070/api/airline';

  airports: Airport[] = [
    { id: 1, code: 'GUA', city: 'Ciudad de Guatemala', country: 'Guatemala' },
    { id: 2, code: 'MIA', city: 'Miami', country: 'Estados Unidos' },
    { id: 3, code: 'MEX', city: 'Ciudad de México', country: 'México' },
    { id: 4, code: 'MAD', city: 'Madrid', country: 'España' },
    { id: 5, code: 'SAL', city: 'San Salvador', country: 'El Salvador' }
  ];

  dashboard: Dashboard = { totalSearches: 0, webSearches: 0, integrationSearches: 0, totalReservations: 0, confirmedReservations: 0, canceledReservations: 0 };
  flights: Flight[] = [];
  adminFlights: Flight[] = [];
  selectedFlight: Flight | null = null;
  confirmedReservation: ReservationResponse | null = null;
  reservationDetail: ReservationDetail | null = null;

  loading = false;
  adminLoading = false;
  errorMessage = '';
  successMessage = '';
  adminMessage = '';
  activeTab: 'booking' | 'info' | 'admin' | 'partners' | 'users' | 'reports' = 'booking';

  search = {
    originCode: 'GUA', destinationCode: 'MIA', departureDate: '2026-05-10', passengers: 2,
    seatType: 'TURISTA', roundTrip: false, source: 'WEB', minPrice: null as number | null,
    maxPrice: null as number | null, flightType: '', minRating: null as number | null
  };

  traveler = { firstName: 'Josue', lastName: 'Pineda', email: 'cliente@demo.com', dateOfBirth: '2000-01-01', nationality: 'Guatemalteca' };
  payment = { cardNumber: '4111111111111111', cvv: '123', cardHolderName: 'Josue Pineda', billingAddress: 'Ciudad de Guatemala' };
  reservationCode = '';
  cancelReason = 'Cancelación operativa por mantenimiento de aeronave.';

  adminFlight = {
    id: 0, flightCode: 'AV-9090', originCode: 'GUA', destinationCode: 'MEX', departureTime: '2026-05-20T08:00', arrivalTime: '2026-05-20T11:00',
    seatType: 'TURISTA', flightType: 'DIRECTO', scaleCity: '', price: 300, totalSeats: 50, reservedSeats: 0, active: true,
    ratingAverage: 4.7, baggageInfo: 'Artículo personal + equipaje de mano 10kg', aircraft: 'Airbus A320', gate: 'A4'
  };

  users: UserDto[] = [];
  notifications: NotificationDto[] = [];
  partners: PartnerDto[] = [];
  reportEmail = "reportes@demo.com";
  partnerForm = { id: 0, partnerCode: "HOTELCHAIN", name: "HotelChain Collection", apiKey: "HOTELCHAIN-DEMO-KEY-2026", discountPercent: 10, contactEmail: "hotelchain@example.com", callbackUrl: "http://localhost:5225/api/provider-notifications/airline", active: true };
  reviews: FlightReview[] = [];
  currentUser: UserDto | null = null;
  authToken = "";
  authMessage = "";
  loginForm = { email: "admin@aerolink.com", password: "Admin12345" };
  registerForm = { email: "nuevo@demo.com", password: "Cliente123", firstName: "Nuevo", lastName: "Cliente", age: 25, country: "Guatemala", passportNumber: "P-DEMO-NEW", captcha: "AERO2026" };
  reviewForm = { userName: "Josue Pineda", email: "cliente@demo.com", rating: 5, commentText: "Excelente servicio y abordaje ordenado." };

  constructor() { this.bootstrap(); }

  bootstrap(): void { this.loadAirports(); this.loadDashboard(); this.loadAdminFlights(); this.loadUsers(); this.loadNotifications(); this.loadPartners(); }

  loadAirports(): void {
    this.http.get<Airport[]>(`${this.apiBase}/airports`).pipe(timeout(8000)).subscribe({
      next: data => { if (Array.isArray(data) && data.length > 0) this.airports = data; this.cdr.detectChanges(); },
      error: err => console.warn('Aeropuertos locales usados por fallback.', err)
    });
  }

  loadDashboard(): void {
    this.http.get<Dashboard>(`${this.apiBase}/analytics/dashboard`).pipe(timeout(8000)).subscribe({
      next: data => { this.dashboard = data; this.cdr.detectChanges(); },
      error: err => console.warn('No se pudo cargar dashboard.', err)
    });
  }

  searchFlights(): void {
    this.loading = true; this.errorMessage = ''; this.successMessage = ''; this.selectedFlight = null; this.flights = [];
    const request: any = {
      originCode: this.search.originCode, destinationCode: this.search.destinationCode, departureDate: this.search.departureDate,
      passengers: Number(this.search.passengers), seatType: this.search.seatType, roundTrip: this.search.roundTrip, source: this.search.source
    };
    if (this.search.minPrice !== null) request.minPrice = Number(this.search.minPrice);
    if (this.search.maxPrice !== null) request.maxPrice = Number(this.search.maxPrice);
    if (this.search.flightType) request.flightType = this.search.flightType;
    if (this.search.minRating !== null) request.minRating = Number(this.search.minRating);

    this.http.post<Flight[]>(`${this.apiBase}/flights/search`, request).pipe(timeout(10000)).subscribe({
      next: data => {
        this.loading = false; this.flights = Array.isArray(data) ? data : [];
        if (this.flights.length === 0) this.errorMessage = 'No se encontraron vuelos con los filtros seleccionados.';
        this.loadDashboard(); this.cdr.detectChanges();
      },
      error: err => this.fail(err, 'No se pudo buscar vuelos.')
    });
  }

  viewFlightDetail(flight: Flight): void {
    this.http.get<Flight>(`${this.apiBase}/flights/${flight.id}`).pipe(timeout(8000)).subscribe({
      next: data => { this.selectedFlight = data; this.loadReviews(data.id); this.cdr.detectChanges(); },
      error: err => this.fail(err, 'No se pudo cargar detalle de vuelo.')
    });
  }

  reserveFlight(flight: Flight): void {
    this.loading = true; this.errorMessage = ''; this.successMessage = '';
    const request = { flightId: flight.id, firstName: this.traveler.firstName, lastName: this.traveler.lastName, email: this.traveler.email,
      passengers: Number(this.search.passengers), dateOfBirth: this.traveler.dateOfBirth, nationality: this.traveler.nationality,
      cardNumber: this.payment.cardNumber, cvv: this.payment.cvv, cardHolderName: this.payment.cardHolderName, billingAddress: this.payment.billingAddress };

    this.http.post<ReservationResponse>(`${this.apiBase}/reservations`, request).pipe(timeout(10000)).subscribe({
      next: response => {
        this.loading = false; this.confirmedReservation = response; this.reservationCode = response.reservationCode;
        this.successMessage = `Reserva confirmada: ${response.reservationCode}. Total: $${response.totalAmount}.`;
        this.loadDashboard(); this.cdr.detectChanges();
        setTimeout(() => document.getElementById('receipt')?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 150);
      },
      error: err => this.fail(err, 'No se pudo reservar el vuelo. Revisa pasajero y checkout.')
    });
  }

  getReservation(): void {
    if (!this.reservationCode.trim()) { this.errorMessage = 'Ingresa un código de reserva.'; return; }
    this.loading = true; this.errorMessage = ''; this.reservationDetail = null;
    this.http.get<ReservationDetail>(`${this.apiBase}/reservations/${encodeURIComponent(this.reservationCode.trim())}`).pipe(timeout(8000)).subscribe({
      next: data => { this.loading = false; this.reservationDetail = data; this.cdr.detectChanges(); },
      error: err => this.fail(err, 'No se pudo consultar la reserva.')
    });
  }

  cancelReservation(): void {
    if (!this.reservationDetail) return;
    this.loading = true; this.errorMessage = ''; this.successMessage = '';
    this.http.post(`${this.apiBase}/reservations/${encodeURIComponent(this.reservationDetail.reservationCode)}/cancel`, {}).pipe(timeout(8000)).subscribe({
      next: () => { this.loading = false; this.successMessage = 'Reserva cancelada y asientos liberados.'; this.getReservation(); this.searchFlights(); this.loadDashboard(); this.loadNotifications(); this.loadPartners(); },
      error: err => this.fail(err, 'No se pudo cancelar la reserva.')
    });
  }

  loadAdminFlights(): void {
    this.http.get<Flight[]>(`${this.apiBase}/admin/flights`).pipe(timeout(8000)).subscribe({
      next: data => { this.adminFlights = Array.isArray(data) ? data : []; this.cdr.detectChanges(); },
      error: err => console.warn('No se pudo cargar admin flights.', err)
    });
  }

  saveAdminFlight(): void {
    this.adminLoading = true; this.adminMessage = ''; this.errorMessage = '';
    const payload = { ...this.adminFlight, departureTime: this.toApiDateTime(this.adminFlight.departureTime), arrivalTime: this.toApiDateTime(this.adminFlight.arrivalTime), price: Number(this.adminFlight.price), totalSeats: Number(this.adminFlight.totalSeats), reservedSeats: Number(this.adminFlight.reservedSeats), ratingAverage: Number(this.adminFlight.ratingAverage) };
    const call = this.adminFlight.id > 0
      ? this.http.put(`${this.apiBase}/admin/flights/${this.adminFlight.id}`, payload)
      : this.http.post(`${this.apiBase}/admin/flights`, payload);
    call.pipe(timeout(10000)).subscribe({
      next: () => { this.adminLoading = false; this.adminMessage = this.adminFlight.id > 0 ? 'Vuelo actualizado.' : 'Vuelo creado.'; this.resetAdminForm(); this.loadAdminFlights(); },
      error: err => this.failAdmin(err, 'No se pudo guardar el vuelo.')
    });
  }

  editAdminFlight(flight: Flight): void {
    this.activeTab = 'admin';
    this.adminFlight = { id: flight.id, flightCode: flight.flightCode, originCode: flight.originCode, destinationCode: flight.destinationCode,
      departureTime: this.toInputDateTime(flight.departureTime), arrivalTime: this.toInputDateTime(flight.arrivalTime), seatType: flight.seatType,
      flightType: flight.flightType, scaleCity: flight.scaleCity ?? '', price: Number(flight.price), totalSeats: flight.totalSeats,
      reservedSeats: flight.reservedSeats, active: flight.active, ratingAverage: Number(flight.ratingAverage ?? 4.5),
      baggageInfo: flight.baggageInfo ?? '', aircraft: flight.aircraft ?? '', gate: flight.gate ?? '' };
  }

  deactivateFlight(flight: Flight): void { this.adminAction(`${this.apiBase}/admin/flights/${flight.id}`, 'DELETE', 'Vuelo desactivado.'); }
  reactivateFlight(flight: Flight): void { this.adminAction(`${this.apiBase}/admin/flights/${flight.id}/reactivate`, 'POST', 'Vuelo reactivado.'); }

  cancelFlightByAirline(flight: Flight): void {
    const reason = (this.cancelReason || '').trim();
    if (!reason) {
      this.adminMessage = 'Debes ingresar un motivo para cancelar el vuelo completo.';
      return;
    }

    const ok = confirm(
      `Vas a CANCELAR EL VUELO COMPLETO ${flight.flightCode}.\n\n` +
      `Esto lo marcará como inactivo, cancelará reservas confirmadas asociadas y liberará inventario.\n\n` +
      `Motivo: ${reason}\n\n¿Deseas continuar?`
    );

    if (!ok) {
      return;
    }

    this.adminLoading = true;
    this.adminMessage = '';

    this.http.post(`${this.apiBase}/admin/flights/${flight.id}/cancel-flight`, { reason }).pipe(timeout(10000)).subscribe({
      next: () => {
        this.adminLoading = false;
        this.adminMessage = 'Vuelo completo cancelado por aerolínea. Reservas afectadas actualizadas e inventario liberado.';
        this.loadAdminFlights();
        this.loadDashboard();
      },
      error: err => this.failAdmin(err, 'No se pudo cancelar el vuelo completo.')
    });
  }

  adminAction(url: string, method: 'POST' | 'DELETE', message: string): void {
    this.adminLoading = true; this.adminMessage = '';
    const call = method === 'POST' ? this.http.post(url, {}) : this.http.delete(url);
    call.pipe(timeout(8000)).subscribe({
      next: () => { this.adminLoading = false; this.adminMessage = message; this.loadAdminFlights(); },
      error: err => this.failAdmin(err, message)
    });
  }

  resetAdminForm(): void {
    this.adminFlight = { id: 0, flightCode: 'AV-9090', originCode: 'GUA', destinationCode: 'MEX', departureTime: '2026-05-20T08:00', arrivalTime: '2026-05-20T11:00', seatType: 'TURISTA', flightType: 'DIRECTO', scaleCity: '', price: 300, totalSeats: 50, reservedSeats: 0, active: true, ratingAverage: 4.7, baggageInfo: 'Artículo personal + equipaje de mano 10kg', aircraft: 'Airbus A320', gate: 'A4' };
  }

  hotelPartnerUrl(): string {
    return `http://localhost:5127/partner-flights?originCode=${encodeURIComponent(this.search.originCode)}&destinationCode=${encodeURIComponent(this.search.destinationCode)}&departureDate=${encodeURIComponent(this.search.departureDate)}&passengers=${this.search.passengers}&seatType=${encodeURIComponent(this.search.seatType)}`;
  }

  printReceipt(): void { window.print(); }

  loadUsers(): void {
    this.http.get<UserDto[]>(`${this.apiBase}/auth/users`).pipe(timeout(8000)).subscribe({
      next: data => { this.users = Array.isArray(data) ? data : []; this.cdr.detectChanges(); },
      error: err => console.warn("No se pudieron cargar usuarios.", err)
    });
  }

  registerUser(): void {
    this.authMessage = "";
    this.http.post<UserDto>(`${this.apiBase}/auth/register`, this.registerForm).pipe(timeout(8000)).subscribe({
      next: user => { this.authMessage = `Usuario registrado: ${user.email}`; this.loadUsers(); this.cdr.detectChanges(); },
      error: err => { this.authMessage = `No se pudo registrar. ${this.errorText(err)}`; this.cdr.detectChanges(); }
    });
  }

  loginUser(): void {
    this.authMessage = "";
    this.http.post<LoginResponse>(`${this.apiBase}/auth/login`, this.loginForm).pipe(timeout(8000)).subscribe({
      next: res => { this.currentUser = res.user; this.authToken = res.token; this.authMessage = `Login correcto: ${res.user.email} (${res.user.role})`; this.cdr.detectChanges(); },
      error: err => { this.authMessage = `Login falló. ${this.errorText(err)}`; this.cdr.detectChanges(); }
    });
  }

  updateUserRole(user: UserDto, role: string): void {
    this.http.put(`${this.apiBase}/auth/users/role`, { userId: user.id, role }).pipe(timeout(8000)).subscribe({
      next: () => { this.authMessage = "Rol actualizado."; this.loadUsers(); },
      error: err => { this.authMessage = `No se pudo actualizar rol. ${this.errorText(err)}`; this.cdr.detectChanges(); }
    });
  }

  loadReviews(flightId: number): void {
    this.http.get<FlightReview[]>(`${this.apiBase}/reviews?flightId=${flightId}`).pipe(timeout(8000)).subscribe({
      next: data => { this.reviews = Array.isArray(data) ? data : []; this.cdr.detectChanges(); },
      error: err => console.warn("No se pudieron cargar comentarios.", err)
    });
  }

  addReview(parentId: number | null = null): void {
    if (!this.selectedFlight) { this.errorMessage = "Selecciona primero un vuelo."; return; }
    const request = { flightId: this.selectedFlight.id, parentId, userName: this.reviewForm.userName, email: this.reviewForm.email, rating: parentId ? null : Number(this.reviewForm.rating), commentText: this.reviewForm.commentText };
    this.http.post<FlightReview>(`${this.apiBase}/reviews`, request).pipe(timeout(8000)).subscribe({
      next: () => { this.reviewForm.commentText = ""; this.loadReviews(this.selectedFlight!.id); this.viewFlightDetail(this.selectedFlight!); },
      error: err => this.fail(err, "No se pudo guardar comentario.")
    });
  }

  loadNotifications(): void {
    this.http.get<NotificationDto[]>(`${this.apiBase}/notifications?limit=25`).pipe(timeout(8000)).subscribe({
      next: data => { this.notifications = Array.isArray(data) ? data : []; this.cdr.detectChanges(); },
      error: err => console.warn("No se pudieron cargar notificaciones.", err)
    });
  }

  loadPartners(): void {
    this.http.get<PartnerDto[]>(`${this.apiBase}/admin/partners`).pipe(timeout(8000)).subscribe({
      next: data => { this.partners = Array.isArray(data) ? data : []; this.cdr.detectChanges(); },
      error: err => console.warn("No se pudieron cargar partners.", err)
    });
  }

  savePartner(): void {
    const payload = { ...this.partnerForm, discountPercent: Number(this.partnerForm.discountPercent) };
    const call = this.partnerForm.id > 0
      ? this.http.put(`${this.apiBase}/admin/partners/${this.partnerForm.id}`, payload)
      : this.http.post(`${this.apiBase}/admin/partners`, payload);
    call.pipe(timeout(8000)).subscribe({
      next: () => { this.adminMessage = this.partnerForm.id > 0 ? "Partner actualizado." : "Partner creado."; this.resetPartnerForm(); this.loadPartners(); this.cdr.detectChanges(); },
      error: err => this.failAdmin(err, "No se pudo guardar partner.")
    });
  }

  editPartner(p: PartnerDto): void {
    this.partnerForm = { id: p.id, partnerCode: p.partnerCode, name: p.name, apiKey: p.apiKey, discountPercent: Number(p.discountPercent), contactEmail: p.contactEmail, callbackUrl: p.callbackUrl || "", active: p.active };
  }

  deactivatePartner(p: PartnerDto): void {
    this.http.delete(`${this.apiBase}/admin/partners/${p.id}`).pipe(timeout(8000)).subscribe({
      next: () => { this.adminMessage = "Partner desactivado."; this.loadPartners(); this.cdr.detectChanges(); },
      error: err => this.failAdmin(err, "No se pudo desactivar partner.")
    });
  }

  resetPartnerForm(): void {
    this.partnerForm = { id: 0, partnerCode: "AGENCIA-DEMO", name: "Agencia Demo Travel", apiKey: "AGENCIA-DEMO-KEY-2026", discountPercent: 5, contactEmail: "agencia-demo@example.com", callbackUrl: "http://localhost:8085/api/agency/provider-notifications", active: true };
  }

  exportSearchesCsv(): void {
    const email = encodeURIComponent(this.reportEmail || "");
    window.open(`${this.apiBase}/analytics/searches/export?limit=100&email=${email}`, "_blank");
  }

  sendPendingNotifications(): void {
    this.http.post<any>(`${this.apiBase}/notifications/send-pending`, {}).pipe(timeout(8000)).subscribe({
      next: res => { this.adminMessage = `${res.message} (${res.updated} registros)`; this.loadNotifications(); this.cdr.detectChanges(); },
      error: err => this.failAdmin(err, "No se pudieron marcar notificaciones.")
    });
  }

  downloadPdf(code: string): void {
    if (!code) return;
    window.open(`${this.apiBase}/reservations/${encodeURIComponent(code)}/pdf`, "_blank");
  }

  generateHotelToken(code: string): void {
    this.http.post<any>(`${this.apiBase}/reservations/${encodeURIComponent(code)}/hotel-token`, {}).pipe(timeout(8000)).subscribe({
      next: res => { window.open(res.hotelUrl || this.hotelPartnerUrl(), "_blank"); },
      error: () => window.open(this.hotelPartnerUrl(), "_blank")
    });
  }

  private fail(err: any, fallback: string): void { console.error(err); this.loading = false; this.errorMessage = `${fallback} ${this.errorText(err)}`; this.cdr.detectChanges(); }
  private failAdmin(err: any, fallback: string): void { console.error(err); this.adminLoading = false; this.adminMessage = `${fallback} ${this.errorText(err)}`; this.cdr.detectChanges(); }
  private errorText(err: any): string { return err?.error?.error || err?.error?.message || err?.message || ''; }
  private toApiDateTime(value: string): string { const v = (value || '').replace('T', ' '); return v.length === 16 ? `${v}:00` : v; }
  private toInputDateTime(value: string): string { return (value || '').replace(' ', 'T').substring(0, 16); }
}
