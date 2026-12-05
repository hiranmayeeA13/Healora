package com.clinic.model;

/**
 * Abstract base class representing a person in the clinic system.
 * Demonstrates abstraction and inheritance for Patient and Doctor.
 */
public abstract class Person {
    private String id;
    private String name;

    public Person(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /**
     * Polymorphic summary method overridden by subclasses.
     */
    public abstract String displayInfo();
}
