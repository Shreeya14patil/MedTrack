package com.medtrack.app.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.medtrack.app.R;
import com.medtrack.app.api.ApiService;
import com.medtrack.app.api.RetrofitClient;
import com.medtrack.app.model.HospitalStatus;
import com.medtrack.app.model.User;
import com.medtrack.app.reminder.ReminderHelper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PatientDashboardActivity extends AppCompatActivity {

    private TextView tvPatientHospitalStatus;
    private TextView tvPatientName, tvPatientAge, tvPatientPhone, tvPatientVillage, tvPatientLastVisit;
    private Button btnViewPrescriptions, btnViewReports, btnLogout;

    private static final String PREF_NAME = "MedTrackPrefs";
    private static final String KEY_USER_ID = "logged_in_user_id";

    private long patientId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient_dashboard);

        setTitle("Patient Dashboard");

        // Retrieve logged in user ID
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        patientId = prefs.getLong(KEY_USER_ID, -1);

        if (patientId == -1) {
            Toast.makeText(this, "Session invalid. Please login again.", Toast.LENGTH_SHORT).show();
            handleLogout();
            return;
        }

        // Initialize UI Elements
        tvPatientHospitalStatus = findViewById(R.id.tvPatientHospitalStatus);
        tvPatientName = findViewById(R.id.tvPatientName);
        tvPatientAge = findViewById(R.id.tvPatientAge);
        tvPatientPhone = findViewById(R.id.tvPatientPhone);
        tvPatientVillage = findViewById(R.id.tvPatientVillage);
        tvPatientLastVisit = findViewById(R.id.tvPatientLastVisit);
        
        btnViewPrescriptions = findViewById(R.id.btnViewPrescriptions);
        btnViewReports = findViewById(R.id.btnViewReports);
        btnLogout = findViewById(R.id.btnLogout);

        // Set Button Listeners
        btnViewPrescriptions.setOnClickListener(v -> {
            Intent intent = new Intent(this, PrescriptionsListActivity.class);
            intent.putExtra("patientId", patientId);
            startActivity(intent);
        });

        btnViewReports.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReportsListActivity.class);
            intent.putExtra("patientId", patientId);
            startActivity(intent);
        });

        btnLogout.setOnClickListener(v -> handleLogout());

        // Load Dashboard Data
        loadHospitalStatus();
        loadPatientProfile();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadHospitalStatus();
        loadPatientProfile();
    }

    private void loadHospitalStatus() {
        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.getHospitalStatus().enqueue(new Callback<HospitalStatus>() {
            @Override
            public void onResponse(Call<HospitalStatus> call, Response<HospitalStatus> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String status = response.body().getStatus();
                    tvPatientHospitalStatus.setText(status);
                    
                    if ("OPEN".equalsIgnoreCase(status)) {
                        tvPatientHospitalStatus.setTextColor(getResources().getColor(R.color.white));
                        tvPatientHospitalStatus.setBackgroundColor(getResources().getColor(R.color.status_open));
                    } else {
                        tvPatientHospitalStatus.setTextColor(getResources().getColor(R.color.white));
                        tvPatientHospitalStatus.setBackgroundColor(getResources().getColor(R.color.status_closed));
                    }
                }
            }

            @Override
            public void onFailure(Call<HospitalStatus> call, Throwable t) {
                // Fail silently or set status error
                tvPatientHospitalStatus.setText("UNKNOWN");
            }
        });
    }

    private void loadPatientProfile() {
        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.getPatientById(patientId).enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                if (response.isSuccessful() && response.body() != null) {
                    User patient = response.body();
                    tvPatientName.setText(patient.getName());
                    tvPatientAge.setText(patient.getAge() != null ? String.valueOf(patient.getAge()) : "N/A");
                    tvPatientPhone.setText(patient.getPhone() != null ? patient.getPhone() : "N/A");
                    tvPatientVillage.setText(patient.getVillage() != null ? patient.getVillage() : "N/A");
                    tvPatientLastVisit.setText(patient.getLastVisitDate() != null ? patient.getLastVisitDate() : "N/A");
                } else {
                    Toast.makeText(PatientDashboardActivity.this, "Failed to load profile details", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<User> call, Throwable t) {
                Toast.makeText(PatientDashboardActivity.this, "Network error reading profile", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Configure Server IP");
        menu.add(0, 2, 0, "Logout");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            RetrofitClient.showIpConfigDialog(this, () -> {
                loadHospitalStatus();
                loadPatientProfile();
            });
            return true;
        } else if (item.getItemId() == 2) {
            handleLogout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void handleLogout() {
        // Cancel medicine reminders WorkManager
        ReminderHelper.cancelReminders(this);

        // Clear only session preferences to prevent wiping configured server IP
        SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
        editor.remove(KEY_USER_ID);
        editor.remove("logged_in_username");
        editor.remove("logged_in_user_role");
        editor.remove("logged_in_user_name");
        editor.apply();

        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
