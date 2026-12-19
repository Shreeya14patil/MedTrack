package com.medtrack.app.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.medtrack.app.R;
import com.medtrack.app.adapter.PatientAdapter;
import com.medtrack.app.api.ApiService;
import com.medtrack.app.api.RetrofitClient;
import com.medtrack.app.model.HospitalStatus;
import com.medtrack.app.model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminDashboardActivity extends AppCompatActivity {

    private SwitchCompat switchHospitalStatus;
    private TextView tvHospitalStatusValue;
    private EditText etSearchName, etSearchVillage, etSearchDisease;
    private Button btnSearch, btnResetSearch;
    private RecyclerView rvPatients;
    private TextView tvEmptyState;
    private FloatingActionButton fabAddPatient;

    private PatientAdapter patientAdapter;
    private List<User> patientList = new ArrayList<>();

    private static final String PREF_NAME = "MedTrackPrefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        setTitle("Admin Dashboard");

        // Initialize UI Elements
        switchHospitalStatus = findViewById(R.id.switchHospitalStatus);
        tvHospitalStatusValue = findViewById(R.id.tvHospitalStatusValue);
        etSearchName = findViewById(R.id.etSearchName);
        etSearchVillage = findViewById(R.id.etSearchVillage);
        etSearchDisease = findViewById(R.id.etSearchDisease);
        btnSearch = findViewById(R.id.btnSearch);
        btnResetSearch = findViewById(R.id.btnResetSearch);
        rvPatients = findViewById(R.id.rvPatients);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        fabAddPatient = findViewById(R.id.fabAddPatient);

        // Setup RecyclerView
        rvPatients.setLayoutManager(new LinearLayoutManager(this));
        patientAdapter = new PatientAdapter(patientList, this::onPatientClicked);
        rvPatients.setAdapter(patientAdapter);

        // Set Click Listeners
        btnSearch.setOnClickListener(v -> searchPatients());
        btnResetSearch.setOnClickListener(v -> resetSearch());
        fabAddPatient.setOnClickListener(v -> {
            Intent intent = new Intent(AdminDashboardActivity.this, AddPatientActivity.class);
            startActivity(intent);
        });

        // Setup Hospital Status Toggle Switch Listener
        switchHospitalStatus.setOnCheckedChangeListener((buttonView, isChecked) -> updateHospitalStatus(isChecked));

        // Initial Data Load
        loadHospitalStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload list when returning to dashboard
        searchPatients();
    }

    private void loadHospitalStatus() {
        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.getHospitalStatus().enqueue(new Callback<HospitalStatus>() {
            @Override
            public void onResponse(Call<HospitalStatus> call, Response<HospitalStatus> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String status = response.body().getStatus();
                    boolean isOpen = "OPEN".equalsIgnoreCase(status);
                    
                    // Temporarily disable listener to prevent triggering updates on UI load
                    switchHospitalStatus.setOnCheckedChangeListener(null);
                    switchHospitalStatus.setChecked(isOpen);
                    switchHospitalStatus.setOnCheckedChangeListener((btn, checked) -> updateHospitalStatus(checked));

                    updateStatusUI(status);
                }
            }

            @Override
            public void onFailure(Call<HospitalStatus> call, Throwable t) {
                Toast.makeText(AdminDashboardActivity.this, "Failed to load hospital status", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateHospitalStatus(boolean isOpen) {
        String newStatus = isOpen ? "OPEN" : "CLOSED";
        Map<String, String> body = new HashMap<>();
        body.put("status", newStatus);

        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.updateHospitalStatus(body).enqueue(new Callback<HospitalStatus>() {
            @Override
            public void onResponse(Call<HospitalStatus> call, Response<HospitalStatus> response) {
                if (response.isSuccessful() && response.body() != null) {
                    updateStatusUI(response.body().getStatus());
                    Toast.makeText(AdminDashboardActivity.this, "Hospital status updated to " + newStatus, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(AdminDashboardActivity.this, "Failed to update status", Toast.LENGTH_SHORT).show();
                    // Revert switch to previous state
                    loadHospitalStatus();
                }
            }

            @Override
            public void onFailure(Call<HospitalStatus> call, Throwable t) {
                Toast.makeText(AdminDashboardActivity.this, "Network error updating status", Toast.LENGTH_SHORT).show();
                loadHospitalStatus();
            }
        });
    }

    private void updateStatusUI(String status) {
        tvHospitalStatusValue.setText("STATUS: " + status);
        if ("OPEN".equalsIgnoreCase(status)) {
            tvHospitalStatusValue.setTextColor(getResources().getColor(R.color.status_open));
        } else {
            tvHospitalStatusValue.setTextColor(getResources().getColor(R.color.status_closed));
        }
    }

    private void searchPatients() {
        String name = etSearchName.getText().toString().trim();
        String village = etSearchVillage.getText().toString().trim();
        String disease = etSearchDisease.getText().toString().trim();

        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.getPatients(name, village, disease).enqueue(new Callback<List<User>>() {
            @Override
            public void onResponse(Call<List<User>> call, Response<List<User>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    patientList = response.body();
                    patientAdapter.updateList(patientList);
                    
                    if (patientList.isEmpty()) {
                        tvEmptyState.setVisibility(View.VISIBLE);
                        rvPatients.setVisibility(View.GONE);
                    } else {
                        tvEmptyState.setVisibility(View.GONE);
                        rvPatients.setVisibility(View.VISIBLE);
                    }
                } else {
                    Toast.makeText(AdminDashboardActivity.this, "Search failed", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<User>> call, Throwable t) {
                Toast.makeText(AdminDashboardActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void resetSearch() {
        etSearchName.setText("");
        etSearchVillage.setText("");
        etSearchDisease.setText("");
        searchPatients();
    }

    private void onPatientClicked(User patient) {
        // Open AddPatientActivity in Edit Mode
        Intent intent = new Intent(this, AddPatientActivity.class);
        intent.putExtra("patient", patient);
        startActivity(intent);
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
                searchPatients();
            });
            return true;
        } else if (item.getItemId() == 2) {
            handleLogout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void handleLogout() {
        // Clear only session preferences to prevent wiping configured server IP
        SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
        editor.remove("logged_in_user_id");
        editor.remove("logged_in_username");
        editor.remove("logged_in_user_role");
        editor.remove("logged_in_user_name");
        editor.apply();

        Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
