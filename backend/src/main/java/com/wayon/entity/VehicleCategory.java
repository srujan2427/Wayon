package com.wayon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "vehicle_categories")
public class VehicleCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "display_name", nullable = false, length = 60)
    private String displayName;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "eta_minutes", nullable = false)
    private int etaMinutes;

    @Column(name = "base_fare", nullable = false, precision = 10, scale = 2)
    private BigDecimal baseFare;

    @Column(name = "per_km_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal perKmRate;

    @Column(name = "per_min_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal perMinRate;

    @Column(name = "platform_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal platformFee;

    @Column(name = "tax_rate_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRatePct;

    @Column(name = "minimum_fare", nullable = false, precision = 10, scale = 2)
    private BigDecimal minimumFare;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public int getCapacity() { return capacity; }
    public int getEtaMinutes() { return etaMinutes; }
    public BigDecimal getBaseFare() { return baseFare; }
    public BigDecimal getPerKmRate() { return perKmRate; }
    public BigDecimal getPerMinRate() { return perMinRate; }
    public BigDecimal getPlatformFee() { return platformFee; }
    public BigDecimal getTaxRatePct() { return taxRatePct; }
    public BigDecimal getMinimumFare() { return minimumFare; }
    public int getSortOrder() { return sortOrder; }
    public boolean isActive() { return active; }
}
