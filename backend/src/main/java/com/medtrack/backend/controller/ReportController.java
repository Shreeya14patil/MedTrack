package com.medtrack.backend.controller;

import com.medtrack.backend.entity.Report;
import com.medtrack.backend.entity.User;
import com.medtrack.backend.repository.ReportRepository;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ReportController {

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    @Value("${medtrack.upload-dir}")
    private String uploadDir;

    // Get reports for a patient
    @GetMapping("/patients/{patientId}/reports")
    public ResponseEntity<?> getReportsByPatient(@PathVariable Long patientId) {
        Optional<User> patientOpt = userRepository.findById(patientId);
        if (patientOpt.isEmpty() || !"PATIENT".equalsIgnoreCase(patientOpt.get().getRole())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", "Patient not found"));
        }
        List<Report> reports = reportRepository.findByPatientId(patientId);
        return ResponseEntity.ok(reports);
    }

    // Upload a new report (Patient side)
    @PostMapping("/reports")
    public ResponseEntity<?> uploadReport(
            @RequestParam("patientId") Long patientId,
            @RequestParam("title") String title,
            @RequestParam("file") MultipartFile file
    ) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "File is required"));
        }
        if (title == null || title.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Title is required"));
        }

        Optional<User> patientOpt = userRepository.findById(patientId);
        if (patientOpt.isEmpty() || !"PATIENT".equalsIgnoreCase(patientOpt.get().getRole())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Valid Patient ID is required"));
        }

        String savedFilename;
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
                    .body(Map.of("message", "Failed to save uploaded report file: " + e.getMessage()));
        }

        Report report = new Report();
        report.setPatient(patientOpt.get());
        report.setTitle(title.trim());
        report.setFilePath(savedFilename);

        Report saved = reportRepository.save(report);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
