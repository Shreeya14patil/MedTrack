package com.medtrack.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hospital_status")
public class HospitalStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String status;

    public HospitalStatus() {
    }

    public HospitalStatus(String status) {
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}