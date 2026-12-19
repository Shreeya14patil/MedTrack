package com.medtrack.backend.controller;

import com.medtrack.backend.entity.Prescription;
import com.medtrack.backend.entity.User;
import com.medtrack.backend.repository.PrescriptionRepository;
import com.medtrack.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class PrescriptionController {

    @Autowired
    private PrescriptionRepository prescriptionRepository;

    @Autowired
    private UserRepository userRepository;

    @Value("${medtrack.upload-dir}")
    private String uploadDir;

    // Get prescriptions for a specific patient
    @GetMapping("/patients/{patientId}/prescriptions")
    public ResponseEntity<?> getPrescriptionsByPatient(@PathVariable Long patientId) {
        Optional<User> patientOpt = userRepository.findById(patientId);
        if (patientOpt.isEmpty() || !"PATIENT".equalsIgnoreCase(patientOpt.get().getRole())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Patient not found"));
        }
        List<Prescription> prescriptions = prescriptionRepository.findByPatientId(patientId);
        return ResponseEntity.ok(prescriptions);
    }

    // Add a new prescription (Admin side)
    @PostMapping("/prescriptions")
    public ResponseEntity<?> addPrescription(
            @RequestParam("patientId") Long patientId,
            @RequestParam("medicineName") String medicineName,
            @RequestParam("startDate") String startDateStr,
            @RequestParam("durationDays") Integer durationDays,
            @RequestParam(value = "dosage", required = false) String dosage,
            @RequestParam(value = "instructions", required = false) String instructions,
            @RequestParam(value = "file", required = false) MultipartFile file
    ) {
        Optional<User> patientOpt = userRepository.findById(patientId);
        if (patientOpt.isEmpty() || !"PATIENT".equalsIgnoreCase(patientOpt.get().getRole())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Valid Patient ID is required"));
        }

        LocalDate startDate;
        try {
            startDate = LocalDate.parse(startDateStr);
        } catch (DateTimeParseException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Invalid start date format. Use YYYY-MM-DD"));
        }

        String savedFilename = null;
        if (file != null && !file.isEmpty()) {
            try {
                String originalFilename = file.getOriginalFilename();
                String extension = "";
                if (originalFilename != null && originalFilename.lastIndexOf(".") != -1) {
                    extension = originalFilename.substring(originalFilename.lastIndexOf("."));
                }
                savedFilename = UUID.randomUUID().toString() + extension;
                Path targetPath = Paths.get(uploadDir).resolve(savedFilename);
                Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("message", "Failed to save uploaded file: " + e.getMessage()));
            }
        }

        Prescription prescription = new Prescription();
        prescription.setPatient(patientOpt.get());
        prescription.setMedicineName(medicineName);
        prescription.setStartDate(startDate);
        prescription.setDurationDays(durationDays);
        prescription.setDosage(dosage);
        prescription.setInstructions(instructions);
        prescription.setFilePath(savedFilename);

        Prescription saved = prescriptionRepository.save(prescription);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
