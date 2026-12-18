package com.mediqueue.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "doctors")
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String specialization;

    @Column(nullable = false)
    private String qualification;

    @Column(nullable = false, unique = true)
    private String registrationNumber;

    @Column(nullable = false)
    private String roomNumber;

    @Column(nullable = false, length = 4, unique = true)
    private String tokenPrefix;

    @Column(nullable = false)
    private int avgConsultMinutes = 10;

    @Column(nullable = false)
    private boolean available = true;

    @Column(nullable = false)
    private String scheduleWindow = "09:00 AM - 02:00 PM, 05:00 PM - 08:30 PM";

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

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getQualification() {
        return qualification;
    }

    public void setQualification(String qualification) {
        this.qualification = qualification;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getTokenPrefix() {
        return tokenPrefix;
    }

    public void setTokenPrefix(String tokenPrefix) {
        this.tokenPrefix = tokenPrefix;
    }

    public int getAvgConsultMinutes() {
        return avgConsultMinutes;
    }

    public void setAvgConsultMinutes(int avgConsultMinutes) {
        this.avgConsultMinutes = avgConsultMinutes;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getScheduleWindow() {
        return scheduleWindow;
    }

    public void setScheduleWindow(String scheduleWindow) {
        this.scheduleWindow = scheduleWindow;
    }
}
