package com.medtrack.app.model;

import java.io.Serializable;

public class HospitalStatus implements Serializable {
    private Long id;
    private String status;
    private String updatedAt;

    public HospitalStatus() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
