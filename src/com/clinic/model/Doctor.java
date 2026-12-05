package com.clinic.model;

/**
 * Represents a clinic doctor.
 * The application uses one predefined sample doctor instance.
 */
public class Doctor extends Person {
    private String specialization;

    public Doctor(String doctorId, String doctorName, String specialization) {
        super(doctorId, doctorName);
        this.specialization = specialization;
    }

    public String getDoctorId() {
        return getId();
    }

    public void setDoctorId(String doctorId) {
        setId(doctorId);
    }

    public String getDoctorName() {
        return getName();
    }

    public void setDoctorName(String doctorName) {
        setName(doctorName);
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String displayDoctorInfo() {
        return String.format("Doctor [%s] %s (%s)",
                getDoctorId(), getDoctorName(), specialization);
    }

    @Override
    public String displayInfo() {
        return displayDoctorInfo();
    }

    @Override
    public String toString() {
        return displayDoctorInfo();
    }
}
