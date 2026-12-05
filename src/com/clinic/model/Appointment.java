package com.clinic.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Represents a scheduled or cancelled medical appointment.
 * Encapsulates appointment details and conflict-checking behavior.
 */
public class Appointment {
    private String appointmentId;
    private Patient patient;
    private Doctor doctor;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private String reason;
    private AppointmentStatus status;

    public Appointment(String appointmentId, Patient patient, Doctor doctor,
                       LocalDate appointmentDate, LocalTime appointmentTime, String reason) {
        this.appointmentId = appointmentId;
        this.patient = patient;
        this.doctor = doctor;
        this.appointmentDate = appointmentDate;
        this.appointmentTime = appointmentTime;
        this.reason = reason;
        this.status = AppointmentStatus.SCHEDULED;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public Patient getPatient() {
        return patient;
    }

    public void setPatient(Patient patient) {
        this.patient = patient;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public void setDoctor(Doctor doctor) {
        this.doctor = doctor;
    }

    public LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    public void setAppointmentDate(LocalDate appointmentDate) {
        this.appointmentDate = appointmentDate;
    }

    public LocalTime getAppointmentTime() {
        return appointmentTime;
    }

    public void setAppointmentTime(LocalTime appointmentTime) {
        this.appointmentTime = appointmentTime;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        this.status = status;
    }

    public boolean isScheduled() {
        return this.status == AppointmentStatus.SCHEDULED;
    }

    public void cancel() {
        this.status = AppointmentStatus.CANCELLED;
    }

    /**
     * Checks whether this appointment conflicts with a proposed slot.
     * Cancelled appointments do not block time slots.
     */
    public boolean clashesWith(Doctor targetDoctor, LocalDate targetDate, LocalTime targetTime) {
        return this.status == AppointmentStatus.SCHEDULED
                && this.doctor.getDoctorId().equals(targetDoctor.getDoctorId())
                && this.appointmentDate.equals(targetDate)
                && this.appointmentTime.equals(targetTime);
    }

    public String displayAppointmentDetails() {
        return String.format("[%s] %s (%s) | %s %s | %s | Reason: %s | Status: %s",
                appointmentId,
                patient.getName(),
                patient.getPatientId(),
                appointmentDate,
                appointmentTime,
                doctor.getDoctorName(),
                reason,
                status);
    }

    @Override
    public String toString() {
        return displayAppointmentDetails();
    }
}
