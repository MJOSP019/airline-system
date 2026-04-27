package com.aerolinea.services;

import com.aerolinea.config.Database;
import com.aerolinea.models.FlightReviewDto;
import com.aerolinea.models.FlightReviewRequest;
import com.aerolinea.repositories.ReviewRepository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

public class ReviewService {
    private final ReviewRepository repo = new ReviewRepository();

    public List<FlightReviewDto> list(int flightId) throws Exception {
        if (flightId <= 0) throw new IllegalArgumentException("Debe enviar vuelo válido.");
        try (Connection cn = Database.getConnection()) { return repo.findByFlight(cn, flightId); }
    }

    public FlightReviewDto create(FlightReviewRequest request) throws Exception {
        validate(request);
        try (Connection cn = Database.getConnection()) { return repo.insert(cn, request); }
    }

    private void validate(FlightReviewRequest r) {
        if (r == null || r.flightId <= 0) throw new IllegalArgumentException("Debe enviar vuelo válido.");
        if (r.userName == null || r.userName.isBlank()) throw new IllegalArgumentException("Debe enviar nombre.");
        if (r.commentText == null || r.commentText.isBlank()) throw new IllegalArgumentException("Debe enviar comentario.");
        if (r.parentId == null && (r.rating == null || r.rating.compareTo(BigDecimal.ZERO) < 0 || r.rating.compareTo(new BigDecimal("5")) > 0)) {
            throw new IllegalArgumentException("Rating debe estar entre 0 y 5.");
        }
    }
}
