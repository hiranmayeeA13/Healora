package com.clinic;

import com.clinic.model.Doctor;
import com.clinic.model.Patient;
import com.clinic.server.ClinicHttpServer;
import com.clinic.service.AppointmentManager;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

/**
 * Application entry point for Healora — Personal Health Appointment Scheduler.
 * Initializes two sample doctors, loads demonstration data, and starts the built-in HttpServer.
 */
public class Main {
    private static final int PORT =
    Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));

    public static void main(String[] args) {
        // 1. Two predefined sample doctors for the clinic
        Doctor drNandini = new Doctor("D001", "Dr. Nandini Rao", "General Physician");
        Doctor drArjun = new Doctor("D002", "Dr. Arjun Mehta", "Internal Medicine");
        AppointmentManager manager = new AppointmentManager(List.of(drNandini, drArjun));

        // 2. Load sample patients and appointments for immediate demonstration
        loadSampleData(manager);

        // 3. Locate web directory
        Path webRoot = resolveWebRoot();
        ClinicHttpServer httpServer = new ClinicHttpServer(manager, webRoot, PORT);

        try {
            httpServer.start();
            String url = "http://localhost:" + PORT;
            System.out.println("==========================================================");
            System.out.println("  Healora — Personal Health Appointment Scheduler");
            System.out.println("  Developed by Team CogniHex");
            System.out.println("  Sample Doctors:");
            for (Doctor doc : manager.getDoctors()) {
                System.out.println("    - " + doc.displayDoctorInfo());
            }
            System.out.println("  Server running at: " + url);
            System.out.println("  Web root: " + webRoot.toAbsolutePath());
            System.out.println("  Press Ctrl+C to stop the server.");
            System.out.println("==========================================================");

            if (!Boolean.getBoolean("clinic.noBrowser") && Desktop.isDesktopSupported()) {
                try {
                    Desktop.getDesktop().browse(URI.create(url));
                } catch (Exception ignored) {
                    // Safe fallback if browser launch is unavailable
                }
            }

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nShutting down Healora Personal Health Appointment Scheduler...");
                httpServer.stop();
            }));
        } catch (IOException e) {
            System.err.println("Failed to start server on port " + PORT + ": " + e.getMessage());
            System.exit(1);
        }
    }

    public static void loadSampleData(AppointmentManager manager) {
        Patient p1 = manager.registerPatient("Aarav Sharma", 32, "9876543210");
        Patient p2 = manager.registerPatient("Priya Nair", 28, "9123456780");
        Patient p3 = manager.registerPatient("Rohan Verma", 45, "9988776655");
        Patient p4 = manager.registerPatient("Meera Iyer", 54, "9011223344");

        String today = LocalDate.now().toString();
        String tomorrow = LocalDate.now().plusDays(1).toString();

        manager.bookAppointment(p1.getPatientId(), "D001", today, "09:30", "Routine Health Checkup");
        manager.bookAppointment(p2.getPatientId(), "D001", today, "10:30", "Seasonal Fever & Cough");
        var cancelledAppt = manager.bookAppointment(p3.getPatientId(), "D002", today, "11:30", "Blood Pressure Follow-up");
        manager.cancelAppointment(cancelledAppt.getAppointmentId());
        manager.bookAppointment(p4.getPatientId(), "D002", tomorrow, "14:00", "Annual Wellness Review");
    }

    private static Path resolveWebRoot() {
        Path direct = Paths.get("web");
        if (Files.isDirectory(direct)) {
            return direct;
        }
        Path parent = Paths.get("..", "web");
        if (Files.isDirectory(parent)) {
            return parent;
        }
        return direct.toAbsolutePath();
    }
}
