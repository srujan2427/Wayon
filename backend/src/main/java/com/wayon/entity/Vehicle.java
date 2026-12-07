package com.wayon.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id", nullable = false, unique = true)
    private Driver driver;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private VehicleCategory category;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(name = "registration_number", nullable = false, unique = true, length = 30)
    private String registrationNumber;

    @Column(nullable = false, length = 40)
    private String color;

    @Column(name = "model_year", nullable = false)
    private int modelYear;

    public Long getId() { return id; }
    public Driver getDriver() { return driver; }
    public VehicleCategory getCategory() { return category; }
    public String getModel() { return model; }
    public String getRegistrationNumber() { return registrationNumber; }
    public String getColor() { return color; }
    public int getModelYear() { return modelYear; }
}
