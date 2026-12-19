package com.medtrack.backend.repository;

import com.medtrack.backend.entity.HospitalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HospitalStatusRepository extends JpaRepository<HospitalStatus, Long> {

    Optional<HospitalStatus> findFirstByOrderByIdDesc();

}