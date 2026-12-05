package com.clinic.test;

import com.clinic.exception.SchedulingConflictException;
import com.clinic.exception.ValidationException;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;
import com.clinic.service.AppointmentManager;

import java.time.LocalDate;
import java.util.List;

/**
 * Automated verification suite covering all 12 hackathon test scenarios,
 * two-doctor scheduling, and non-saving (dry-run) validation mode.
 */
public class AppointmentManagerTest {

    public static void main(String[] args) {
        Doctor drNandini = new Doctor("D001", "Dr. Nandini Rao", "General Physician");
        Doctor drArjun = new Doctor("D002", "Dr. Arjun Mehta", "Internal Medicine");
        AppointmentManager manager = new AppointmentManager(List.of(drNandini, drArjun));

        String today = LocalDate.now().toString();
        String tomorrow = LocalDate.now().plusDays(1).toString();
        String yesterday = LocalDate.now().minusDays(1).toString();

        // 1. Register a new patient (save=true) and dry-run (save=false)
        Patient previewPatient = manager.registerPatient("Temp Guest", 24, "9876500000", false);
        assertTrue("PREVIEW".equals(previewPatient.getPatientId()), "Dry-run patient should return PREVIEW ID");
        assertTrue(manager.getAllPatients().isEmpty(), "Dry-run patient must NOT be saved");

        Patient p1 = manager.registerPatient("Aarav Sharma", 30, "9876543210");
        Patient p2 = manager.registerPatient("Priya Nair", 26, "9123456789");
        assertTrue("P001".equals(p1.getPatientId()), "Scenario 1: First patient ID should be P001");
        assertTrue("P002".equals(p2.getPatientId()), "Scenario 1: Second patient ID should be P002");

        // 2. Book an available appointment (and verify dry-run booking does not save)
        Appointment previewAppt = manager.bookAppointment(p1.getPatientId(), "D001", today, "10:00", "Checkup", false);
        assertTrue("PREVIEW".equals(previewAppt.getAppointmentId()), "Dry-run booking should return PREVIEW ID");
        assertTrue(manager.getAllAppointments().isEmpty(), "Dry-run booking must NOT be saved");

        Appointment a1 = manager.bookAppointment(p1.getPatientId(), "D001", today, "10:00", "General Checkup");
        assertTrue("A001".equals(a1.getAppointmentId()), "Scenario 2: First appointment ID should be A001");
        assertTrue(a1.getStatus() == AppointmentStatus.SCHEDULED, "Scenario 2: Status should be SCHEDULED");

        // 3 & 4. Book another appointment with SAME doctor at SAME date and time -> verify conflict
        boolean conflictDetected = false;
        try {
            manager.bookAppointment(p2.getPatientId(), "D001", today, "10:00", "Fever");
        } catch (SchedulingConflictException e) {
            conflictDetected = true;
        }
        assertTrue(conflictDetected, "Scenario 3 & 4: Conflict must be detected for same doctor/date/time");

        // Two-doctor check: Booking SECOND doctor (D002) at same date and time (10:00) must succeed!
        Appointment aOtherDoc = manager.bookAppointment(p2.getPatientId(), "D002", today, "10:00", "Consultation");
        assertTrue("A002".equals(aOtherDoc.getAppointmentId()), "Two-doctor: D002 should be bookable at 10:00");

        // 5. Book an appointment with D001 at a different time
        Appointment a2 = manager.bookAppointment(p2.getPatientId(), "D001", today, "11:00", "Fever");
        assertTrue("A003".equals(a2.getAppointmentId()), "Scenario 5: Second D001 appointment should succeed at 11:00");

        // 6. Cancel an existing appointment
        Appointment cancelled = manager.cancelAppointment(a1.getAppointmentId());
        assertTrue(cancelled.getStatus() == AppointmentStatus.CANCELLED, "Scenario 6: Cancelled status expected");
        assertTrue(manager.getAllAppointments().size() == 3, "Scenario 6: Cancelled appointment remains in history");

        // 7. Book another appointment in the previously cancelled time slot
        Appointment a3 = manager.bookAppointment(p2.getPatientId(), "D001", today, "10:00", "Follow-up");
        assertTrue("A004".equals(a3.getAppointmentId()), "Scenario 7: Previously cancelled slot should be bookable");

        // 8. Search for a patient
        List<Patient> searchByName = manager.searchPatients("Aarav");
        List<Patient> searchById = manager.searchPatients("P002");
        assertTrue(searchByName.size() == 1 && searchByName.get(0).getPatientId().equals("P001"),
                "Scenario 8: Search patient by name");
        assertTrue(searchById.size() == 1 && searchById.get(0).getName().equals("Priya Nair"),
                "Scenario 8: Search patient by ID");

        // 9. Display all appointments
        manager.bookAppointment(p1.getPatientId(), "D001", tomorrow, "09:30", "Lab Review");
        assertTrue(manager.getAllAppointments().size() == 5, "Scenario 9: All 5 appointments should be listed");

        // 10. Display appointments for a selected date
        List<Appointment> todayList = manager.getDailyAppointments(LocalDate.parse(today));
        assertTrue(todayList.size() == 4, "Scenario 10: Today should have 4 appointments (3 scheduled, 1 cancelled)");

        // 11. Submit empty fields
        assertValidationThrows(() -> manager.registerPatient("", 25, "9876543210"),
                "Scenario 11: Empty patient name must fail");
        assertValidationThrows(() -> manager.bookAppointment(p1.getPatientId(), "D001", today, "12:00", ""),
                "Scenario 11: Empty reason must fail");

        // 12. Enter invalid dates and times (and past date)
        assertValidationThrows(() -> manager.bookAppointment(p1.getPatientId(), "D001", "2026-99-99", "12:00", "Checkup"),
                "Scenario 12: Invalid date format must fail");
        assertValidationThrows(() -> manager.bookAppointment(p1.getPatientId(), "D001", today, "25:99", "Checkup"),
                "Scenario 12: Invalid time format must fail");
        assertValidationThrows(() -> manager.bookAppointment(p1.getPatientId(), "D001", yesterday, "12:00", "Checkup"),
                "Scenario 12: Past date must fail");

        // 13. Delete patient removes patient and their appointments
        Patient tempToDelete = manager.registerPatient("Delete Me", 40, "9111122222");
        manager.bookAppointment(tempToDelete.getPatientId(), "D001", tomorrow, "15:00", "Check");
        manager.deletePatient(tempToDelete.getPatientId());
        assertTrue(manager.findPatientById(tempToDelete.getPatientId()) == null,
                "Deleted patient must not be found");

        System.out.println("ALL 12 TEST SCENARIOS + 2-DOCTOR + DRY-RUN + DELETE TESTS PASSED SUCCESSFULLY.");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
    }

    private static void assertValidationThrows(Runnable action, String message) {
        try {
            action.run();
            throw new AssertionError("FAILED (expected ValidationException): " + message);
        } catch (ValidationException expected) {
            // Expected
        }
    }
}
