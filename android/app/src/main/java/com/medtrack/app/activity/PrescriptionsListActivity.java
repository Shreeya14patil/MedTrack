package com.medtrack.app.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.medtrack.app.R;
import com.medtrack.app.adapter.PrescriptionAdapter;
import com.medtrack.app.api.ApiService;
import com.medtrack.app.api.RetrofitClient;
import com.medtrack.app.model.Prescription;
import com.medtrack.app.model.User;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PrescriptionsListActivity extends AppCompatActivity {

    private SwipeRefreshLayout swipeRefreshPrescriptions;
    private RecyclerView rvPrescriptions;
    private TextView tvPrescriptionsEmpty;
    private FloatingActionButton fabAddPrescription;

    private PrescriptionAdapter prescriptionAdapter;
    private List<Prescription> prescriptionList = new ArrayList<>();
    
    private long patientId;
    private String patientName = "Patient";
    private boolean isAdmin = false;

    private static final String PREF_NAME = "MedTrackPrefs";
    private static final String KEY_USER_ROLE = "logged_in_user_role";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prescriptions_list);

        // Fetch context details
        Intent intent = getIntent();
        patientId = intent.getLongExtra("patientId", -1);
        
        if (patientId == -1) {
            Toast.makeText(this, "Patient details missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Check if admin is viewing this page
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String role = prefs.getString(KEY_USER_ROLE, "");
        isAdmin = "ADMIN".equalsIgnoreCase(role);

        // Initialize UI Elements
        swipeRefreshPrescriptions = findViewById(R.id.swipeRefreshPrescriptions);
        rvPrescriptions = findViewById(R.id.rvPrescriptions);
        tvPrescriptionsEmpty = findViewById(R.id.tvPrescriptionsEmpty);
        fabAddPrescription = findViewById(R.id.fabAddPrescription);

        // Setup RecyclerView
        rvPrescriptions.setLayoutManager(new LinearLayoutManager(this));
        prescriptionAdapter = new PrescriptionAdapter(prescriptionList, this::openFile);
        rvPrescriptions.setAdapter(prescriptionAdapter);

        // Setup Swipe Refresh
        swipeRefreshPrescriptions.setOnRefreshListener(this::loadPrescriptions);

        // Configure Admin specific items
        if (isAdmin) {
            fabAddPrescription.setVisibility(View.VISIBLE);
            loadPatientName(); // Fetch name to display on add screen
            fabAddPrescription.setOnClickListener(v -> {
                Intent addIntent = new Intent(PrescriptionsListActivity.this, AddPrescriptionActivity.class);
                addIntent.putExtra("patientId", patientId);
                addIntent.putExtra("patientName", patientName);
                startActivity(addIntent);
            });
        } else {
            fabAddPrescription.setVisibility(View.GONE);
        }

        loadPrescriptions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPrescriptions();
    }

    private void loadPatientName() {
        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.getPatientById(patientId).enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                if (response.isSuccessful() && response.body() != null) {
                    patientName = response.body().getName();
                    setTitle(patientName + "'s Prescriptions");
                }
            }

            @Override
            public void onFailure(Call<User> call, Throwable t) {
                // Fail silently
            }
        });
    }

    private void loadPrescriptions() {
        swipeRefreshPrescriptions.setRefreshing(true);
        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.getPrescriptions(patientId).enqueue(new Callback<List<Prescription>>() {
            @Override
            public void onResponse(Call<List<Prescription>> call, Response<List<Prescription>> response) {
                swipeRefreshPrescriptions.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    prescriptionList = response.body();
                    prescriptionAdapter.updateList(prescriptionList);

                    if (prescriptionList.isEmpty()) {
                        tvPrescriptionsEmpty.setVisibility(View.VISIBLE);
                        rvPrescriptions.setVisibility(View.GONE);
                    } else {
                        tvPrescriptionsEmpty.setVisibility(View.GONE);
                        rvPrescriptions.setVisibility(View.VISIBLE);
                    }
                } else {
                    Toast.makeText(PrescriptionsListActivity.this, "Failed to load prescriptions", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Prescription>> call, Throwable t) {
                swipeRefreshPrescriptions.setRefreshing(false);
                Toast.makeText(PrescriptionsListActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openFile(Prescription prescription) {
        if (prescription.getFilePath() == null) return;
        
        // Build URL link to served static files on backend
        String ipAddress = RetrofitClient.getServerIp(this);
        String url = "http://" + ipAddress + ":8080/api/files/" + prescription.getFilePath();

        // Launch Browser / System viewer
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No handler to open attachment. Please install a browser or PDF reader.", Toast.LENGTH_LONG).show();
        }
    }
}
