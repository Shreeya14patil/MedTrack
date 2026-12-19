package com.medtrack.backend.controller;

import com.medtrack.backend.entity.HospitalStatus;
import com.medtrack.backend.repository.HospitalStatusRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/hospital-status")
@CrossOrigin(origins = "*")
public class HospitalStatusController {

    @Autowired
    private HospitalStatusRepository hospitalStatusRepository;

    @GetMapping
    public ResponseEntity<HospitalStatus> getStatus() {

        Optional<HospitalStatus> statusOpt =
                hospitalStatusRepository.findFirstByOrderByIdDesc();

        if (statusOpt.isPresent()) {
            return ResponseEntity.ok(statusOpt.get());
        }

        HospitalStatus defaultStatus = new HospitalStatus();
        defaultStatus.setStatus("OPEN");

        hospitalStatusRepository.save(defaultStatus);

        return ResponseEntity.ok(defaultStatus);
    }

    @PutMapping
    public ResponseEntity<?> updateStatus(@RequestBody Map<String, String> request) {

        String status = request.get("status");

        if (status == null ||
                !(status.equalsIgnoreCase("OPEN")
                        || status.equalsIgnoreCase("CLOSED"))) {

            Map<String, String> response = new HashMap<>();
            response.put("message", "Status must be OPEN or CLOSED");

            return ResponseEntity.badRequest().body(response);
        }

        HospitalStatus hospitalStatus;

        Optional<HospitalStatus> statusOpt =
                hospitalStatusRepository.findFirstByOrderByIdDesc();

        if (statusOpt.isPresent()) {
            hospitalStatus = statusOpt.get();
        } else {
            hospitalStatus = new HospitalStatus();
        }

        hospitalStatus.setStatus(status.toUpperCase());

        hospitalStatusRepository.save(hospitalStatus);

        return ResponseEntity.ok(hospitalStatus);
    }
}