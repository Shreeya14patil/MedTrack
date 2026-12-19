package com.medtrack.backend.controller;

import com.medtrack.backend.entity.User;
import com.medtrack.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "*")
public class PatientController {

    @Autowired
    private UserRepository userRepository;

    // Get/Search Patients
    @GetMapping
    public ResponseEntity<List<User>> getPatients(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String village,
            @RequestParam(required = false) String disease) {

        String searchName = (name != null && !name.trim().isEmpty()) ? name.trim() : null;
        String searchVillage = (village != null && !village.trim().isEmpty()) ? village.trim() : null;
        String searchDisease = (disease != null && !disease.trim().isEmpty()) ? disease.trim() : null;

        List<User> patients =
                userRepository.searchPatients(searchName, searchVillage, searchDisease);

        return ResponseEntity.ok(patients);
    }

    // Get Patient by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getPatientById(@PathVariable Long id) {

        Optional<User> userOpt = userRepository.findById(id);

        if (userOpt.isPresent() &&
                "PATIENT".equalsIgnoreCase(userOpt.get().getRole())) {
            return ResponseEntity.ok(userOpt.get());
        }

        Map<String, String> response = new HashMap<>();
        response.put("message", "Patient not found");

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    // Add Patient
    @PostMapping
    public ResponseEntity<?> addPatient(@RequestBody User patient) {

        if (patient.getUsername() == null || patient.getUsername().trim().isEmpty()) {
            Map<String, String> response = new HashMap<>();
            response.put("message", "Username is required");
            return ResponseEntity.badRequest().body(response);
        }

        if (patient.getPassword() == null || patient.getPassword().trim().isEmpty()) {
            Map<String, String> response = new HashMap<>();
            response.put("message", "Password is required");
            return ResponseEntity.badRequest().body(response);
        }

        if (patient.getName() == null || patient.getName().trim().isEmpty()) {
            Map<String, String> response = new HashMap<>();
            response.put("message", "Patient name is required");
            return ResponseEntity.badRequest().body(response);
        }

        if (userRepository.findByUsername(patient.getUsername().trim()).isPresent()) {
            Map<String, String> response = new HashMap<>();
            response.put("message", "Username already exists");
            return ResponseEntity.badRequest().body(response);
        }

        patient.setUsername(patient.getUsername().trim());
        patient.setPassword(patient.getPassword().trim());
        patient.setName(patient.getName().trim());

        if (patient.getPhone() != null && !patient.getPhone().trim().isEmpty()) {
            String phone = patient.getPhone().trim();
            if (phone.length() != 10 || !phone.matches("\\d+")) {
                Map<String, String> response = new HashMap<>();
                response.put("message", "Phone number must be exactly 10 digits");
                return ResponseEntity.badRequest().body(response);
            }
            patient.setPhone(phone);
        }

        patient.setRole("PATIENT");

        User savedPatient = userRepository.save(patient);

        return ResponseEntity.status(HttpStatus.CREATED).body(savedPatient);
    }

    // Update Patient
    @PutMapping("/{id}")
    public ResponseEntity<?> updatePatient(
            @PathVariable Long id,
            @RequestBody User updatedData) {

        Optional<User> userOpt = userRepository.findById(id);

        if (userOpt.isEmpty() ||
                !"PATIENT".equalsIgnoreCase(userOpt.get().getRole())) {

            Map<String, String> response = new HashMap<>();
            response.put("message", "Patient not found");

            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        User patient = userOpt.get();

        // Username
        if (updatedData.getUsername() != null &&
                !updatedData.getUsername().trim().isEmpty()) {

            String newUsername = updatedData.getUsername().trim();

            if (!newUsername.equalsIgnoreCase(patient.getUsername())) {

                if (userRepository.findByUsername(newUsername).isPresent()) {

                    Map<String, String> response = new HashMap<>();
                    response.put("message", "Username already exists");

                    return ResponseEntity.badRequest().body(response);
                }

                patient.setUsername(newUsername);
            }
        }

        // Password
        if (updatedData.getPassword() != null &&
                !updatedData.getPassword().trim().isEmpty()) {
            patient.setPassword(updatedData.getPassword().trim());
        }

        // Name
        if (updatedData.getName() != null &&
                !updatedData.getName().trim().isEmpty()) {
            patient.setName(updatedData.getName().trim());
        }

        if (updatedData.getAge() != null)
            patient.setAge(updatedData.getAge());

        if (updatedData.getPhone() != null && !updatedData.getPhone().trim().isEmpty()) {
            String phone = updatedData.getPhone().trim();
            if (phone.length() != 10 || !phone.matches("\\d+")) {
                Map<String, String> response = new HashMap<>();
                response.put("message", "Phone number must be exactly 10 digits");
                return ResponseEntity.badRequest().body(response);
            }
            patient.setPhone(phone);
        }

        if (updatedData.getVillage() != null)
            patient.setVillage(updatedData.getVillage().trim());

        if (updatedData.getDisease() != null)
            patient.setDisease(updatedData.getDisease().trim());

        if (updatedData.getLastVisitDate() != null)
            patient.setLastVisitDate(updatedData.getLastVisitDate());

        User savedPatient = userRepository.save(patient);

        return ResponseEntity.ok(savedPatient);
    }

    // Delete Patient
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePatient(@PathVariable Long id) {

        Optional<User> userOpt = userRepository.findById(id);

        if (userOpt.isEmpty() ||
                !"PATIENT".equalsIgnoreCase(userOpt.get().getRole())) {

            Map<String, String> response = new HashMap<>();
            response.put("message", "Patient not found");

            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        userRepository.deleteById(id);

        Map<String, String> response = new HashMap<>();
        response.put("message", "Patient deleted successfully");

        return ResponseEntity.ok(response);
    }
}