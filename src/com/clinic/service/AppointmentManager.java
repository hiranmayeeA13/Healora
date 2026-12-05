package com.clinic.service;

import com.clinic.exception.NotFoundException;
import com.clinic.exception.SchedulingConflictException;
import com.clinic.exception.ValidationException;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.Patient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Central service managing doctors, patients, appointments, conflict detection, and clinic statistics.
 * Supports both persistent in-memory registration/booking (save=true) and non-saving preview/dry-run validation (save=false).
 */
public class AppointmentManager {
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final Map<String, Doctor> doctorsById = new LinkedHashMap<>();
    private final Map<String, Patient> patientsById = new LinkedHashMap<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private int patientCounter = 1;
    private int appointmentCounter = 1;

    public AppointmentManager(List<Doctor> doctors) {
        if (doctors == null || doctors.isEmpty()) {
            throw new IllegalArgumentException("At least one doctor must be provided.");
        }
        for (Doctor doc : doctors) {
            if (doc != null) {
                doctorsById.put(doc.getDoctorId().toUpperCase(), doc);
            }
        }
        if (doctorsById.isEmpty()) {
            throw new IllegalArgumentException("At least one valid doctor must be provided.");
        }
    }

    public AppointmentManager(Doctor singleDoctor) {
        this(List.of(singleDoctor));
    }

    public synchronized List<Doctor> getDoctors() {
        return new ArrayList<>(doctorsById.values());
    }

    public synchronized Doctor findDoctorById(String doctorId) {
        String cleanId = sanitize(doctorId).toUpperCase();
        if (cleanId.isEmpty()) {
            return null;
        }
        return doctorsById.get(cleanId);
    }

    public synchronized Doctor getPrimaryDoctor() {
        return doctorsById.values().iterator().next();
    }

    // ---------------- Patient Operations ----------------

    public synchronized Patient registerPatient(String name, int age, String phoneNumber) {
        return registerPatient(name, age, phoneNumber, true);
    }

    public synchronized Patient registerPatient(String name, int age, String phoneNumber, boolean save) {
        String cleanName = sanitize(name);
        String cleanPhone = sanitize(phoneNumber);

        if (cleanName.isEmpty()) {
            throw new ValidationException("Patient name is required.");
        }
        if (age < 1 || age > 120) {
            throw new ValidationException("Patient age must be between 1 and 120.");
        }
        if (cleanPhone.isEmpty()) {
            throw new ValidationException("Phone number is required.");
        }
        String digitsOnly = cleanPhone.replaceAll("\\D", "");
        if (digitsOnly.length() < 7 || digitsOnly.length() > 15) {
            throw new ValidationException("Please enter a valid phone number (7 to 15 digits).");
        }

        if (!save) {
            return new Patient("PREVIEW", cleanName, age, cleanPhone);
        }

        String patientId = generateNextPatientId();
        Patient patient = new Patient(patientId, cleanName, age, cleanPhone);
        patientsById.put(patientId, patient);
        return patient;
    }

    private String generateNextPatientId() {
        String id;
        do {
            id = String.format("P%03d", patientCounter++);
        } while (patientsById.containsKey(id));
        return id;
    }

    public synchronized Patient findPatientById(String patientId) {
        String cleanId = sanitize(patientId).toUpperCase();
        if (cleanId.isEmpty()) {
            return null;
        }
        return patientsById.get(cleanId);
    }

    public synchronized Patient deletePatient(String patientId) {
        String cleanId = sanitize(patientId).toUpperCase();
        if (cleanId.isEmpty()) {
            throw new ValidationException("Patient ID is required to delete.");
        }
        Patient removed = patientsById.remove(cleanId);
        if (removed == null) {
            throw new NotFoundException("No patient found with ID '" + cleanId + "'.");
        }
        appointments.removeIf(a -> a.getPatient().getPatientId().equalsIgnoreCase(cleanId));
        return removed;
    }

    public synchronized List<Patient> getAllPatients() {
        return new ArrayList<>(patientsById.values());
    }

    public synchronized List<Patient> searchPatients(String query) {
        String q = sanitize(query).toLowerCase();
        if (q.isEmpty()) {
            return getAllPatients();
        }
        List<Patient> matches = new ArrayList<>();
        for (Patient patient : patientsById.values()) {
            if (patient.getPatientId().toLowerCase().contains(q)
                    || patient.getName().toLowerCase().contains(q)
                    || patient.getPhoneNumber().toLowerCase().contains(q)) {
                matches.add(patient);
            }
        }
        return matches;
    }

    // ---------------- Appointment Operations ----------------

    public synchronized Appointment bookAppointment(String patientId, String doctorId, String dateStr, String timeStr, String reason) {
        return bookAppointment(patientId, doctorId, dateStr, timeStr, reason, true);
    }

    public synchronized Appointment bookAppointment(String patientId, String doctorId, String dateStr, String timeStr, String reason, boolean save) {
        String cleanPatientId = sanitize(patientId).toUpperCase();
        String cleanDoctorId = sanitize(doctorId).toUpperCase();
        String cleanDate = sanitize(dateStr);
        String cleanTime = sanitize(timeStr);
        String cleanReason = sanitize(reason);

        if (cleanPatientId.isEmpty()) {
            throw new ValidationException("Please select a registered patient.");
        }
        Patient patient = patientsById.get(cleanPatientId);
        if (patient == null) {
            throw new NotFoundException("Patient with ID '" + cleanPatientId + "' was not found. Please register the patient first.");
        }

        Doctor doctor = cleanDoctorId.isEmpty() ? getPrimaryDoctor() : doctorsById.get(cleanDoctorId);
        if (doctor == null) {
            throw new NotFoundException("Doctor with ID '" + cleanDoctorId + "' was not found.");
        }

        if (cleanDate.isEmpty()) {
            throw new ValidationException("Appointment date is required (yyyy-MM-dd).");
        }
        if (cleanTime.isEmpty()) {
            throw new ValidationException("Appointment time is required (HH:mm).");
        }
        if (cleanReason.isEmpty()) {
            throw new ValidationException("Reason for appointment is required.");
        }

        LocalDate date = parseDate(cleanDate);
        LocalTime time = parseTime(cleanTime);

        if (date.isBefore(LocalDate.now())) {
            throw new ValidationException("Past appointment dates cannot be booked. Please choose today or a future date.");
        }

        if (hasConflict(doctor, date, time)) {
            throw new SchedulingConflictException(
                    String.format("Time slot conflict: %s already has a scheduled appointment on %s at %s. Please choose another time or doctor.",
                            doctor.getDoctorName(), date.format(DATE_FORMATTER), time.format(TIME_FORMATTER))
            );
        }

        if (!save) {
            return new Appointment("PREVIEW", patient, doctor, date, time, cleanReason);
        }

        String appointmentId = generateNextAppointmentId();
        Appointment appointment = new Appointment(appointmentId, patient, doctor, date, time, cleanReason);
        appointments.add(appointment);
        return appointment;
    }

    private String generateNextAppointmentId() {
        String id;
        do {
            id = String.format("A%03d", appointmentCounter++);
        } while (findAppointmentByIdInternal(id) != null);
        return id;
    }

    public synchronized boolean hasConflict(Doctor doctor, LocalDate date, LocalTime time) {
        for (Appointment existing : appointments) {
            if (existing.clashesWith(doctor, date, time)) {
                return true;
            }
        }
        return false;
    }

    public synchronized Appointment cancelAppointment(String appointmentId) {
        String cleanId = sanitize(appointmentId).toUpperCase();
        if (cleanId.isEmpty()) {
            throw new ValidationException("Appointment ID is required to cancel.");
        }
        Appointment appointment = findAppointmentByIdInternal(cleanId);
        if (appointment == null) {
            throw new NotFoundException("No appointment found with ID '" + cleanId + "'.");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new ValidationException("Appointment " + cleanId + " is already cancelled.");
        }
        appointment.cancel();
        return appointment;
    }

    public synchronized Appointment findAppointmentById(String appointmentId) {
        String cleanId = sanitize(appointmentId).toUpperCase();
        if (cleanId.isEmpty()) {
            return null;
        }
        return findAppointmentByIdInternal(cleanId);
    }

    private Appointment findAppointmentByIdInternal(String appointmentId) {
        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentId().equalsIgnoreCase(appointmentId)) {
                return appointment;
            }
        }
        return null;
    }

    public synchronized List<Appointment> getAllAppointments() {
        List<Appointment> sorted = new ArrayList<>(appointments);
        sorted.sort(Comparator.comparing(Appointment::getAppointmentDate)
                .thenComparing(Appointment::getAppointmentTime)
                .thenComparing(Appointment::getAppointmentId));
        return sorted;
    }

    public synchronized List<Appointment> getAppointmentHistory() {
        return getAllAppointments();
    }

    public synchronized List<Appointment> getDailyAppointments(LocalDate date) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentDate().equals(date)) {
                result.add(appointment);
            }
        }
        result.sort(Comparator.comparing(Appointment::getAppointmentTime)
                .thenComparing(Appointment::getAppointmentId));
        return result;
    }

    public synchronized List<Appointment> filterAppointments(String query, LocalDate date, AppointmentStatus status) {
        String q = sanitize(query).toLowerCase();
        List<Appointment> filtered = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (date != null && !appointment.getAppointmentDate().equals(date)) {
                continue;
            }
            if (status != null && appointment.getStatus() != status) {
                continue;
            }
            if (!q.isEmpty()) {
                boolean matchesId = appointment.getAppointmentId().toLowerCase().contains(q);
                boolean matchesPatientId = appointment.getPatient().getPatientId().toLowerCase().contains(q);
                boolean matchesPatientName = appointment.getPatient().getName().toLowerCase().contains(q);
                boolean matchesDoctorName = appointment.getDoctor().getDoctorName().toLowerCase().contains(q);
                boolean matchesReason = appointment.getReason().toLowerCase().contains(q);
                if (!matchesId && !matchesPatientId && !matchesPatientName && !matchesDoctorName && !matchesReason) {
                    continue;
                }
            }
            filtered.add(appointment);
        }
        filtered.sort(Comparator.comparing(Appointment::getAppointmentDate)
                .thenComparing(Appointment::getAppointmentTime)
                .thenComparing(Appointment::getAppointmentId));
        return filtered;
    }

    public synchronized List<String> getOccupiedSlotsForDate(String doctorId, LocalDate date) {
        Doctor doctor = sanitize(doctorId).isEmpty() ? getPrimaryDoctor() : findDoctorById(doctorId);
        List<String> occupied = new ArrayList<>();
        if (doctor == null) {
            return occupied;
        }
        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentDate().equals(date)
                    && appointment.isScheduled()
                    && appointment.getDoctor().getDoctorId().equalsIgnoreCase(doctor.getDoctorId())) {
                occupied.add(appointment.getAppointmentTime().format(TIME_FORMATTER));
            }
        }
        occupied.sort(String::compareTo);
        return occupied;
    }

    public synchronized Map<String, Integer> getDashboardStats() {
        LocalDate today = LocalDate.now();
        int todayCount = 0;
        int cancelledCount = 0;
        int scheduledCount = 0;

        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentDate().equals(today) && appointment.isScheduled()) {
                todayCount++;
            }
            if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
                cancelledCount++;
            } else {
                scheduledCount++;
            }
        }

        Map<String, Integer> stats = new LinkedHashMap<>();
        stats.put("totalPatients", patientsById.size());
        stats.put("totalAppointments", appointments.size());
        stats.put("scheduledAppointments", scheduledCount);
        stats.put("todayAppointments", todayCount);
        stats.put("cancelledAppointments", cancelledCount);
        stats.put("totalDoctors", doctorsById.size());
        return stats;
    }

    // ---------------- Parsing & Validation Helpers ----------------

    public static LocalDate parseDate(String dateStr) {
        try {
            return LocalDate.parse(sanitize(dateStr), DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Invalid date format '" + dateStr + "'. Expected yyyy-MM-dd (e.g., 2026-12-10).");
        }
    }

    public static LocalTime parseTime(String timeStr) {
        try {
            return LocalTime.parse(sanitize(timeStr), TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Invalid time format '" + timeStr + "'. Expected HH:mm in 24-hour format (e.g., 14:30).");
        }
    }

    private static String sanitize(String input) {
        return input == null ? "" : input.trim();
    }
}
