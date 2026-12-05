package com.clinic.model;

/**
 * Represents a registered clinic patient.
 * Inherits common identity fields from Person and adds age and phone number.
 */
public class Patient extends Person {
    private int age;
    private String phoneNumber;

    public Patient(String patientId, String name, int age, String phoneNumber) {
        super(patientId, name);
        this.age = age;
        this.phoneNumber = phoneNumber;
    }

    public String getPatientId() {
        return getId();
    }

    public void setPatientId(String patientId) {
        setId(patientId);
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    /**
     * Displays formatted patient information.
     */
    public String displayPatientInfo() {
        return String.format("Patient [%s] %s | Age: %d | Phone: %s",
                getPatientId(), getName(), age, phoneNumber);
    }

    @Override
    public String displayInfo() {
        return displayPatientInfo();
    }

    @Override
    public String toString() {
        return displayPatientInfo();
    }
}
