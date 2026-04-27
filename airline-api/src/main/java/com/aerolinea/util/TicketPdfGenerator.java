package com.aerolinea.util;

import com.aerolinea.models.ReservationDetailDto;

import java.nio.charset.StandardCharsets;

public final class TicketPdfGenerator {
    private TicketPdfGenerator() {}

    public static byte[] generate(ReservationDetailDto r) {
        String text = "AeroLink Airlines\\n" +
            "Boleto / Comprobante de reserva\\n\\n" +
            "Codigo: " + safe(r.reservationCode) + "\\n" +
            "Vuelo: " + safe(r.flightCode) + "\\n" +
            "Ruta: " + safe(r.originCity) + " -> " + safe(r.destinationCity) + "\\n" +
            "Salida: " + safe(r.departureTime) + "\\n" +
            "Llegada: " + safe(r.arrivalTime) + "\\n" +
            "Pasajero: " + safe(r.firstName) + " " + safe(r.lastName) + "\\n" +
            "Correo: " + safe(r.email) + "\\n" +
            "Pasajeros: " + r.passengers + "\\n" +
            "Total: $" + r.totalAmount + "\\n" +
            "Estado: " + safe(r.status) + "\\n";
        String escaped = text.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)").replace("\r", "");
        String stream = "BT /F1 12 Tf 50 760 Td 14 TL (" + escaped.replace("\n", ") Tj T* (") + ") Tj ET";
        byte[] streamBytes = stream.getBytes(StandardCharsets.ISO_8859_1);

        StringBuilder pdf = new StringBuilder();
        pdf.append("%PDF-1.4\n");
        int o1 = pdf.length();
        pdf.append("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n");
        int o2 = pdf.length();
        pdf.append("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj\n");
        int o3 = pdf.length();
        pdf.append("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >> endobj\n");
        int o4 = pdf.length();
        pdf.append("4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj\n");
        int o5 = pdf.length();
        pdf.append("5 0 obj << /Length ").append(streamBytes.length).append(" >> stream\n");
        pdf.append(stream).append("\nendstream endobj\n");
        int xref = pdf.length();
        pdf.append("xref\n0 6\n0000000000 65535 f \n");
        appendOffset(pdf, o1); appendOffset(pdf, o2); appendOffset(pdf, o3); appendOffset(pdf, o4); appendOffset(pdf, o5);
        pdf.append("trailer << /Root 1 0 R /Size 6 >>\nstartxref\n").append(xref).append("\n%%EOF");
        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static void appendOffset(StringBuilder pdf, int offset) {
        pdf.append(String.format("%010d 00000 n %n", offset));
    }

    private static String safe(String value) { return value == null ? "" : value; }
}
