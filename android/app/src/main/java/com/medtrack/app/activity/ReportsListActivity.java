package com.medtrack.app.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.medtrack.app.R;
import com.medtrack.app.adapter.ReportAdapter;
import com.medtrack.app.api.ApiService;
import com.medtrack.app.api.RetrofitClient;
import com.medtrack.app.model.Report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReportsListActivity extends AppCompatActivity {

    private View cardUploadReport;
    private EditText etReportTitle;
    private Button btnSelectReportFile, btnUploadReport;
    private TextView tvSelectedReportFileName;
    private SwipeRefreshLayout swipeRefreshReports;
    private RecyclerView rvReports;
    private TextView tvReportsEmpty;

    private ReportAdapter reportAdapter;
    private List<Report> reportList = new ArrayList<>();

    private long patientId;
    private boolean isAdmin = false;
    private Uri selectedFileUri = null;

    private static final String PREF_NAME = "MedTrackPrefs";
    private static final String KEY_USER_ROLE = "logged_in_user_role";

    // Register file picker contract
    private final ActivityResultLauncher<String> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    selectedFileUri = uri;
                    tvSelectedReportFileName.setText(getFileName(uri));
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports_list);

        // Fetch intent extras
        Intent intent = getIntent();
        patientId = intent.getLongExtra("patientId", -1);

        if (patientId == -1) {
            Toast.makeText(this, "Patient details missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Check if admin is viewing
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String role = prefs.getString(KEY_USER_ROLE, "");
        isAdmin = "ADMIN".equalsIgnoreCase(role);

        // Initialize UI Elements
        cardUploadReport = findViewById(R.id.cardUploadReport);
        etReportTitle = findViewById(R.id.etReportTitle);
        btnSelectReportFile = findViewById(R.id.btnSelectReportFile);
        btnUploadReport = findViewById(R.id.btnUploadReport);
        tvSelectedReportFileName = findViewById(R.id.tvSelectedReportFileName);
        swipeRefreshReports = findViewById(R.id.swipeRefreshReports);
        rvReports = findViewById(R.id.rvReports);
        tvReportsEmpty = findViewById(R.id.tvReportsEmpty);

        // Setup RecyclerView
        rvReports.setLayoutManager(new LinearLayoutManager(this));
        reportAdapter = new ReportAdapter(reportList, this::openReportFile);
        rvReports.setAdapter(reportAdapter);

        // Setup Swipe Refresh
        swipeRefreshReports.setOnRefreshListener(this::loadReports);

        // Configure Layout Role access
        if (isAdmin) {
            setTitle("Patient Medical Reports");
            cardUploadReport.setVisibility(View.GONE); // Hide upload card for admin
        } else {
            setTitle("My Medical Reports");
            cardUploadReport.setVisibility(View.VISIBLE);
            btnSelectReportFile.setOnClickListener(v -> filePickerLauncher.launch("*/*"));
            btnUploadReport.setOnClickListener(v -> uploadReport());
        }

        loadReports();
    }

    private void loadReports() {
        swipeRefreshReports.setRefreshing(true);
        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.getReports(patientId).enqueue(new Callback<List<Report>>() {
            @Override
            public void onResponse(Call<List<Report>> call, Response<List<Report>> response) {
                swipeRefreshReports.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null) {
                    reportList = response.body();
                    reportAdapter.updateList(reportList);

                    if (reportList.isEmpty()) {
                        tvReportsEmpty.setVisibility(View.VISIBLE);
                        rvReports.setVisibility(View.GONE);
                    } else {
                        tvReportsEmpty.setVisibility(View.GONE);
                        rvReports.setVisibility(View.VISIBLE);
                    }
                } else {
                    Toast.makeText(ReportsListActivity.this, "Failed to fetch reports", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<Report>> call, Throwable t) {
                swipeRefreshReports.setRefreshing(false);
                Toast.makeText(ReportsListActivity.this, "Connection failed: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String getFileName(Uri uri) {
        String result = null;
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result;
    }

    private void uploadReport() {
        String title = etReportTitle.getText().toString().trim();

        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter a report title", Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedFileUri == null) {
            Toast.makeText(this, "Please choose a file to upload", Toast.LENGTH_SHORT).show();
            return;
        }

        btnUploadReport.setEnabled(false);
        Toast.makeText(this, "Uploading report...", Toast.LENGTH_SHORT).show();

        // Convert parameters
        RequestBody rbPatientId = RequestBody.create(String.valueOf(patientId), MediaType.parse("text/plain"));
        RequestBody rbTitle = RequestBody.create(title, MediaType.parse("text/plain"));

        // File part
        MultipartBody.Part filePart = prepareFilePart("file", selectedFileUri);
        if (filePart == null) {
            btnUploadReport.setEnabled(true);
            Toast.makeText(this, "Could not open selected file", Toast.LENGTH_SHORT).show();
            return;
        }

        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.uploadReport(rbPatientId, rbTitle, filePart).enqueue(new Callback<Report>() {
            @Override
            public void onResponse(Call<Report> call, Response<Report> response) {
                btnUploadReport.setEnabled(true);
                if (response.isSuccessful()) {
                    Toast.makeText(ReportsListActivity.this, "Report uploaded successfully!", Toast.LENGTH_SHORT).show();
                    
                    // Reset inputs
                    etReportTitle.setText("");
                    tvSelectedReportFileName.setText("No file selected");
                    selectedFileUri = null;
                    
                    // Refresh listing
                    loadReports();
                } else {
                    Toast.makeText(ReportsListActivity.this, "Upload failed: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<Report> call, Throwable t) {
                btnUploadReport.setEnabled(true);
                Toast.makeText(ReportsListActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private MultipartBody.Part prepareFilePart(String partName, Uri fileUri) {
        try {
            String fileName = getFileName(fileUri);
            InputStream inputStream = getContentResolver().openInputStream(fileUri);
            if (inputStream == null) return null;

            byte[] fileBytes = getBytes(inputStream);
            String mimeType = getContentResolver().getType(fileUri);
            if (mimeType == null) {
                mimeType = "application/octet-stream";
            }

            RequestBody requestFile = RequestBody.create(fileBytes, MediaType.parse(mimeType));
            return MultipartBody.Part.createFormData(partName, fileName, requestFile);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private byte[] getBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
        int bufferSize = 1024;
        byte[] buffer = new byte[bufferSize];
        int len;
        while ((len = inputStream.read(buffer)) != -1) {
            byteBuffer.write(buffer, 0, len);
        }
        return byteBuffer.toByteArray();
    }

    private void openReportFile(Report report) {
        if (report.getFilePath() == null) return;

        String ipAddress = RetrofitClient.getServerIp(this);
        String url = "http://" + ipAddress + ":8080/api/files/" + report.getFilePath();

        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No browser or viewer installed to view file.", Toast.LENGTH_LONG).show();
        }
    }
}
