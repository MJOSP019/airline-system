package com.aerolinea.models;

import java.util.List;
import java.util.Map;

public class AnalyticsDashboardDto {
    public int totalSearches;
    public int webSearches;
    public int integrationSearches;
    public int totalReservations;
    public int confirmedReservations;
    public int canceledReservations;
    public List<Map<String, Object>> topRoutes;
    public List<Map<String, Object>> searchesBySource;
}
