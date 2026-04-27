package com.aerolinea;

import com.aerolinea.controllers.AdminFlightController;
import com.aerolinea.controllers.AirportController;
import com.aerolinea.controllers.AuthController;
import com.aerolinea.controllers.AnalyticsController;
import com.aerolinea.controllers.FlightController;
import com.aerolinea.controllers.HealthController;
import com.aerolinea.controllers.IntegrationController;
import com.aerolinea.controllers.PartnerController;
import com.aerolinea.controllers.ReservationController;
import com.aerolinea.controllers.ReviewController;
import com.aerolinea.controllers.NotificationController;
import com.aerolinea.controllers.HotelTokenController;
import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;

public class App {
    private static final int PORT = 7070;

    public static void main(String[] args) throws Exception {
        Class.forName("oracle.jdbc.OracleDriver");

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        new HealthController().register(server);
        new AuthController().register(server);
        new AirportController().register(server);
        new FlightController().register(server);
        new ReservationController().register(server);
        new AdminFlightController().register(server);
        new PartnerController().register(server);
        new IntegrationController().register(server);
        new AnalyticsController().register(server);
        new ReviewController().register(server);
        new NotificationController().register(server);
        new HotelTokenController().register(server);

        server.setExecutor(null);
        server.start();

        System.out.println("========================================");
        System.out.println(" AeroLink Airline API MVC running on port " + PORT);
        System.out.println(" Health: http://localhost:" + PORT + "/api/airline/health");
        System.out.println(" Integration requires X-Api-Key: HOTELCHAIN-DEMO-KEY-2026");
        System.out.println("========================================");
    }
}
