package tn.stadna.project.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "stadiums")
public class Stadium {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Stadium name is required")
    @Column(nullable = false, length = 100)
    private String name;

    @NotBlank(message = "Location is required")
    @Column(nullable = false, length = 200)
    private String location;

    @OneToOne(mappedBy = "stadium", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @com.fasterxml.jackson.annotation.JsonUnwrapped
    @com.fasterxml.jackson.annotation.JsonManagedReference(value = "stadium-location")
    private StadiumLocation stadiumLocation;

    @NotNull(message = "Capacity is required")
    @Positive(message = "Capacity must be positive")
    @Column(nullable = false)
    private Integer capacity;

    @NotNull(message = "Price per hour is required")
    @Positive(message = "Price per hour must be positive")
    @Column(nullable = false)
    private Double pricePerHour;

    @NotNull(message = "Opening time is required")
    @Column(nullable = false)
    private LocalTime openingTime;

    @NotNull(message = "Closing time is required")
    @Column(nullable = false)
    private LocalTime closingTime;

    @Column(length = 50)
    private String surfaceType;

    @Column(length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private Boolean isActive = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public StadiumLocation getStadiumLocation() {
        return stadiumLocation;
    }

    public void setStadiumLocation(StadiumLocation stadiumLocation) {
        this.stadiumLocation = stadiumLocation;
        if (stadiumLocation != null) {
            stadiumLocation.setStadium(this);
        }
    }

    @Transient
    public Double getLatitude() {
        return stadiumLocation != null ? stadiumLocation.getLatitude() : null;
    }

    @Transient
    public void setLatitude(Double latitude) {
        if (stadiumLocation == null) {
            stadiumLocation = new StadiumLocation();
            stadiumLocation.setStadium(this);
        }
        stadiumLocation.setLatitude(latitude);
    }

    @Transient
    public Double getLongitude() {
        return stadiumLocation != null ? stadiumLocation.getLongitude() : null;
    }

    @Transient
    public void setLongitude(Double longitude) {
        if (stadiumLocation == null) {
            stadiumLocation = new StadiumLocation();
            stadiumLocation.setStadium(this);
        }
        stadiumLocation.setLongitude(longitude);
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public Double getPricePerHour() {
        return pricePerHour;
    }

    public void setPricePerHour(Double pricePerHour) {
        this.pricePerHour = pricePerHour;
    }

    public LocalTime getOpeningTime() {
        return openingTime;
    }

    public void setOpeningTime(LocalTime openingTime) {
        this.openingTime = openingTime;
    }

    public LocalTime getClosingTime() {
        return closingTime;
    }

    public void setClosingTime(LocalTime closingTime) {
        this.closingTime = closingTime;
    }

    public String getSurfaceType() {
        return surfaceType;
    }

    public void setSurfaceType(String surfaceType) {
        this.surfaceType = surfaceType;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
