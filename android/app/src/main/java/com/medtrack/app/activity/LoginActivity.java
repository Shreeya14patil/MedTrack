package com.medtrack.app.activity;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.medtrack.app.R;
import com.medtrack.app.api.ApiService;
import com.medtrack.app.api.RetrofitClient;
import com.medtrack.app.model.User;
import com.medtrack.app.reminder.ReminderHelper;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private EditText etUsername, etPassword;
    private RadioGroup rgRole;
    private Button btnLogin;
    private ProgressBar progressBar;
    private TextView tvServerIpDisplay;
    private View layoutServerConfig;

    private static final String PREF_NAME = "MedTrackPrefs";
    private static final String KEY_USER_ID = "logged_in_user_id";
    private static final String KEY_USERNAME = "logged_in_username";
    private static final String KEY_USER_ROLE = "logged_in_user_role";
    private static final String KEY_USER_NAME = "logged_in_user_name";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Check if user is already logged in
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String role = prefs.getString(KEY_USER_ROLE, null);
        if (role != null) {
            navigateDashboard(role);
            return;
        }

        // Initialize UI Components
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        rgRole = findViewById(R.id.rgRole);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);
        tvServerIpDisplay = findViewById(R.id.tvServerIpDisplay);
        layoutServerConfig = findViewById(R.id.layoutServerConfig);

        updateServerIpDisplay();

        // Setup Login Button Action
        btnLogin.setOnClickListener(v -> handleLogin());

        // Setup Server IP configuration click action
        if (layoutServerConfig != null) {
            layoutServerConfig.setOnClickListener(v -> {
                RetrofitClient.showIpConfigDialog(this, this::updateServerIpDisplay);
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateServerIpDisplay();
    }

    private void updateServerIpDisplay() {
        if (tvServerIpDisplay != null) {
            tvServerIpDisplay.setText("Server IP: " + RetrofitClient.getServerIp(this));
        }
    }

    private void handleLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter all credentials", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnLogin.setEnabled(false);

        // Prepare credentials map
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", username);
        credentials.put("password", password);

        // Call backend API
        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.login(credentials).enqueue(new Callback<User>() {
            @Override
            public void onResponse(Call<User> call, Response<User> response) {
                progressBar.setVisibility(View.GONE);
                btnLogin.setEnabled(true);

                if (response.isSuccessful() && response.body() != null) {
                    User user = response.body();
                    
                    // Verify if selected UI role matches the backend role
                    int selectedRoleId = rgRole.getCheckedRadioButtonId();
                    String expectedRole = (selectedRoleId == R.id.rbAdmin) ? "ADMIN" : "PATIENT";
                    
                    if (!expectedRole.equalsIgnoreCase(user.getRole())) {
                        Toast.makeText(LoginActivity.this, "Access Denied: Incorrect Role Selected", Toast.LENGTH_LONG).show();
                        return;
                    }

                    // Save session details
                    SharedPreferences.Editor editor = getSharedPreferences(PREF_NAME, MODE_PRIVATE).edit();
                    editor.putLong(KEY_USER_ID, user.getId());
                    editor.putString(KEY_USERNAME, user.getUsername());
                    editor.putString(KEY_USER_ROLE, user.getRole().toUpperCase());
                    editor.putString(KEY_USER_NAME, user.getName());
                    editor.apply();

                    // If patient, start daily medicine background reminders
                    if ("PATIENT".equalsIgnoreCase(user.getRole())) {
                        ReminderHelper.scheduleDailyReminder(LoginActivity.this);
                    }

                    Toast.makeText(LoginActivity.this, "Login Successful! Welcome " + user.getName(), Toast.LENGTH_SHORT).show();
                    navigateDashboard(user.getRole());
                } else {
                    Toast.makeText(LoginActivity.this, "Invalid credentials or Server error", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<User> call, Throwable t) {
                progressBar.setVisibility(View.GONE);
                btnLogin.setEnabled(true);
                Toast.makeText(LoginActivity.this, "Connection failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
                // Prompt IP configuration if connection fails
                RetrofitClient.showIpConfigDialog(LoginActivity.this, LoginActivity.this::updateServerIpDisplay);
            }
        });
    }

    private void navigateDashboard(String role) {
        Intent intent;
        if ("ADMIN".equalsIgnoreCase(role)) {
            intent = new Intent(this, AdminDashboardActivity.class);
        } else {
            intent = new Intent(this, PatientDashboardActivity.class);
        }
        startActivity(intent);
        finish();
    }
}
