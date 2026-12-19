package com.medtrack.app.activity;

import android.app.DatePickerDialog;
import android.content.Intent;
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

import com.medtrack.app.R;
import com.medtrack.app.api.ApiService;
import com.medtrack.app.api.RetrofitClient;
import com.medtrack.app.model.Prescription;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AddPrescriptionActivity extends AppCompatActivity {

    private TextView tvPrescriptionPatientName;
    private EditText etMedicineName, etDosage, etInstructions, etPrescriptionStartDate, etDurationDays;
    private Button btnSelectPrescriptionFile, btnSavePrescription;
    private TextView tvSelectedFileName;

    private long patientId;
    private String patientName;
    private Uri selectedFileUri = null;

    // Register file picker contract
    private final ActivityResultLauncher<String> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    selectedFileUri = uri;
                    String fileName = getFileName(uri);
                    tvSelectedFileName.setText(fileName);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_prescription);

        setTitle("Add Prescription");

        // Fetch intent extras
        Intent intent = getIntent();
        patientId = intent.getLongExtra("patientId", -1);
        patientName = intent.getStringExtra("patientName");

        if (patientId == -1) {
            Toast.makeText(this, "Invalid Patient context", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize UI Elements
        tvPrescriptionPatientName = findViewById(R.id.tvPrescriptionPatientName);
        etMedicineName = findViewById(R.id.etMedicineName);
        etDosage = findViewById(R.id.etDosage);
        etInstructions = findViewById(R.id.etInstructions);
        etPrescriptionStartDate = findViewById(R.id.etPrescriptionStartDate);
        etDurationDays = findViewById(R.id.etDurationDays);
        btnSelectPrescriptionFile = findViewById(R.id.btnSelectPrescriptionFile);
        tvSelectedFileName = findViewById(R.id.tvSelectedFileName);
        btnSavePrescription = findViewById(R.id.btnSavePrescription);

        tvPrescriptionPatientName.setText("Patient: " + patientName);

        // Pre-populate start date with today
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        etPrescriptionStartDate.setText(today);

        // Click actions
        etPrescriptionStartDate.setOnClickListener(v -> showDatePicker());
        btnSelectPrescriptionFile.setOnClickListener(v -> selectFile());
        btnSavePrescription.setOnClickListener(v -> savePrescription());
    }

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year1, monthOfYear, dayOfMonth) -> {
                    String formattedDate = String.format(Locale.US, "%04d-%02d-%02d", year1, (monthOfYear + 1), dayOfMonth);
                    etPrescriptionStartDate.setText(formattedDate);
                }, year, month, day);
        datePickerDialog.show();
    }

    private void selectFile() {
        // Accepts images and PDF files
        filePickerLauncher.launch("*/*");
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

    private void savePrescription() {
        String medicineName = etMedicineName.getText().toString().trim();
        String dosage = etDosage.getText().toString().trim();
        String instructions = etInstructions.getText().toString().trim();
        String startDate = etPrescriptionStartDate.getText().toString().trim();
        String durationDays = etDurationDays.getText().toString().trim();

        if (medicineName.isEmpty() || startDate.isEmpty() || durationDays.isEmpty()) {
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Convert string fields to RequestBody parts
        RequestBody rbPatientId = RequestBody.create(String.valueOf(patientId), MediaType.parse("text/plain"));
        RequestBody rbMedicineName = RequestBody.create(medicineName, MediaType.parse("text/plain"));
        RequestBody rbStartDate = RequestBody.create(startDate, MediaType.parse("text/plain"));
        RequestBody rbDurationDays = RequestBody.create(durationDays, MediaType.parse("text/plain"));
        RequestBody rbDosage = RequestBody.create(dosage, MediaType.parse("text/plain"));
        RequestBody rbInstructions = RequestBody.create(instructions, MediaType.parse("text/plain"));

        // File upload Part
        MultipartBody.Part filePart = null;
        if (selectedFileUri != null) {
            filePart = prepareFilePart("file", selectedFileUri);
            if (filePart == null) {
                Toast.makeText(this, "Failed to read attachment file", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        btnSavePrescription.setEnabled(false);
        Toast.makeText(this, "Uploading prescription...", Toast.LENGTH_SHORT).show();

        ApiService apiService = RetrofitClient.getApiService(this);
        apiService.addPrescription(rbPatientId, rbMedicineName, rbStartDate, rbDurationDays, rbDosage, rbInstructions, filePart)
                .enqueue(new Callback<Prescription>() {
                    @Override
                    public void onResponse(Call<Prescription> call, Response<Prescription> response) {
                        btnSavePrescription.setEnabled(true);
                        if (response.isSuccessful()) {
                            Toast.makeText(AddPrescriptionActivity.this, "Prescription saved successfully", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            Toast.makeText(AddPrescriptionActivity.this, "Failed to save prescription: " + response.code(), Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<Prescription> call, Throwable t) {
                        btnSavePrescription.setEnabled(true);
                        Toast.makeText(AddPrescriptionActivity.this, "Connection error: " + t.getMessage(), Toast.LENGTH_LONG).show();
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
}
