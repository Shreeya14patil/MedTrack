package com.medtrack.app.activity;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;
import com.medtrack.app.R;
import com.medtrack.app.api.ApiService;
import com.medtrack.app.api.RetrofitClient;
import com.medtrack.app.model.User;

import java.util.Calendar;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddPatientActivity extends AppCompatActivity {

    private TextView tvAddPatientTitle;
    private EditText etPatientUsername, etPatientPassword, etPatientName, etPatientAge, etPatientPhone, etPatientVillage, etPatientDisease, etPatientLastVisitDate;
    private Button btnSavePatient, btnDeletePatient;
    private TextInputLayout tilPatientPassword, tilPatientPhone;
    private View layoutAdminActions;
    private Button btnViewPatientPrescriptions, btnViewPatientReports;

    private User existingPatient = null;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_patient);

        // Initialize UI Elements
        tvAddPatientTitle = findViewById(R.id.tvAddPatientTitle);
        etPatientUsername = findViewById(R.id.etPatientUsername);
        etPatientPassword = findViewById(R.id.etPatientPassword);
        etPatientName = findViewById(R.id.etPatientName);
        etPatientAge = findViewById(R.id.etPatientAge);
        etPatientPhone = findViewById(R.id.etPatientPhone);
        etPatientVillage = findViewById(R.id.etPatientVillage);
        etPatientDisease = findViewById(R.id.etPatientDisease);
        etPatientLastVisitDate = findViewById(R.id.etPatientLastVisitDate);
        btnSavePatient = findViewById(R.id.btnSavePatient);
        btnDeletePatient = findViewById(R.id.btnDeletePatient);
        tilPatientPassword = findViewById(R.id.tilPatientPassword);
        tilPatientPhone = findViewById(R.id.tilPatientPhone);
        
        // Strictly limit phone number to 10 digits
        etPatientPhone.setFilters(new InputFilter[]{new InputFilter.LengthFilter(10)});
        
        layoutAdminActions = findViewById(R.id.layoutAdminActions);
        btnViewPatientPrescriptions = findViewById(R.id.btnViewPatientPrescriptions);
        btnViewPatientReports = findViewById(R.id.btnViewPatientReports);

        // Configure DatePickerDialog on click
        etPatientLastVisitDate.setOnClickListener(v -> showDatePicker());

        // Check if intent contains an existing patient (Edit Mode)
        Intent intent = getIntent();
        if (intent.hasExtra("patient")) {
            existingPatient = (User) intent.getSerializableExtra("patient");
            isEditMode = true;
            setupEditMode();
        }

        // Setup Buttons Click
        btnSavePatient.setOnClickListener(v -> savePatient());
        btnDeletePatient.setOnClickListener(v -> confirmDeletePatient());
    }

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year1, monthOfYear, dayOfMonth) -> {
                    // Format output as YYYY-MM-DD
                    String formattedDate = String.format(Locale.US, "%04d-%02d-%02d", year1, (monthOfYear + 1), dayOfMonth);
                    etPatientLastVisitDate.setText(formattedDate);
                }, year, month, day);
        datePickerDialog.show();
    }

    private void setupEditMode() {
        tvAddPatientTitle.setText("Edit Patient Profile");
        btnSavePatient.setText("UPDATE PATIENT");
        btnDeletePatient.setVisibility(View.VISIBLE);

        if (layoutAdminActions != null) {
            layoutAdminActions.setVisibility(View.VISIBLE);
            
            btnViewPatientPrescriptions.setOnClickListener(v -> {
                Intent pIntent = new Intent(AddPatientActivity.this, PrescriptionsListActivity.class);
                pIntent.putExtra("patientId", existingPatient.getId());
                startActivity(pIntent);
            });

            btnViewPatientReports.setOnClickListener(v -> {
                Intent rIntent = new Intent(AddPatientActivity.this, ReportsListActivity.class);
                rIntent.putExtra("patientId", existingPatient.getId());
                startActivity(rIntent);
            });
        }

        etPatientUsername.setText(existingPatient.getUsername());
        if (tilPatientPassword != null) {
            tilPatientPassword.setHelperText("Leave blank to keep current password");
        }
        etPatientName.setText(existingPatient.getName());
        etPatientAge.setText(existingPatient.getAge() != null ? String.valueOf(existingPatient.getAge()) : "");
        etPatientPhone.setText(existingPatient.getPhone());
        etPatientVillage.setText(existingPatient.getVillage());
        etPatientDisease.setText(existingPatient.getDisease());
        etPatientLastVisitDate.setText(existingPatient.getLastVisitDate());
    }

    private void savePatient() {
        String username = etPatientUsername.getText().toString().trim();
        String password = etPatientPassword.getText().toString().trim();
        String name = etPatientName.getText().toString().trim();
        String ageStr = etPatientAge.getText().toString().trim();
        String phone = etPatientPhone.getText().toString().trim();
        String village = etPatientVillage.getText().toString().trim();
        String disease = etPatientDisease.getText().toString().trim();
        String lastVisit = etPatientLastVisitDate.getText().toString().trim();

        // Validation checks
        if (username.isEmpty() || name.isEmpty()) {
            Toast.makeText(this, "Username and Name are required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (phone.length() != 10 || !phone.matches("\\d+")) {
            if (tilPatientPhone != null) {
                tilPatientPhone.setError("Enter a valid 10-digit phone number");
            } else {
                Toast.makeText(this, "Enter a valid 10-digit phone number", Toast.LENGTH_SHORT).show();
            }
            return;
        } else {
            if (tilPatientPhone != null) tilPatientPhone.setError(null);
        }

        if (!isEditMode && password.isEmpty()) {
            Toast.makeText(this, "Password is required for new accounts", Toast.LENGTH_SHORT).show();
            return;
        }

        // Build patient model
        User patient = new User();
        patient.setUsername(username);
        if (!password.isEmpty()) {
            patient.setPassword(password);
        } else if (isEditMode) {
            patient.setPassword(existingPatient.getPassword()); // Keep existing password
        }
        patient.setName(name);
        patient.setAge(!ageStr.isEmpty() ? Integer.parseInt(ageStr) : null);
        patient.setPhone(phone);
        patient.setVillage(village);
        patient.setDisease(disease);
        patient.setLastVisitDate(!lastVisit.isEmpty() ? lastVisit : null);
        patient.setRole("PATIENT");

        ApiService apiService = RetrofitClient.getApiService(this);

        if (isEditMode) {
            // Update Operation
            apiService.updatePatient(existingPatient.getId(), patient).enqueue(new Callback<User>() {
                @Override
                public void onResponse(Call<User> call, Response<User> response) {
                    if (response.isSuccessful()) {
                        Toast.makeText(AddPatientActivity.this, "Patient updated successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(AddPatientActivity.this, "Update failed: Username may be taken", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<User> call, Throwable t) {
                    Toast.makeText(AddPatientActivity.this, "Network error updating patient", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Creation Operation
            apiService.addPatient(patient).enqueue(new Callback<User>() {
                @Override
                public void onResponse(Call<User> call, Response<User> response) {
                    if (response.isSuccessful()) {
                        Toast.makeText(AddPatientActivity.this, "Patient registered successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(AddPatientActivity.this, "Creation failed: Username may be taken", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<User> call, Throwable t) {
                    Toast.makeText(AddPatientActivity.this, "Network error registering patient", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void confirmDeletePatient() {
        if (existingPatient == null) return;

        new AlertDialog.Builder(this)
                .setTitle("Delete Patient")
                .setMessage("Are you sure you want to permanently delete patient " + existingPatient.getName() + "?")
                .setPositiveButton("Yes, Delete", (dialog, which) -> deletePatient())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deletePatient() {
        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.deletePatient(existingPatient.getId()).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(AddPatientActivity.this, "Patient deleted successfully", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(AddPatientActivity.this, "Delete failed", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(AddPatientActivity.this, "Network error deleting patient", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
