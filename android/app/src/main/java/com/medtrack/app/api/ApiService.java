package com.medtrack.app.api;

import com.medtrack.app.model.HospitalStatus;
import com.medtrack.app.model.Prescription;
import com.medtrack.app.model.Report;
import com.medtrack.app.model.User;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {

    @POST("auth/login")
    Call<User> login(@Body Map<String, String> credentials);

    @GET("hospital-status")
    Call<HospitalStatus> getHospitalStatus();

    @PUT("hospital-status")
    Call<HospitalStatus> updateHospitalStatus(@Body Map<String, String> body);

    @GET("patients")
    Call<List<User>> getPatients(
            @Query("name") String name,
            @Query("village") String village,
            @Query("disease") String disease
    );

    @GET("patients/{id}")
    Call<User> getPatientById(@Path("id") Long id);

    @POST("patients")
    Call<User> addPatient(@Body User patient);

    @PUT("patients/{id}")
    Call<User> updatePatient(@Path("id") Long id, @Body User patient);

    @DELETE("patients/{id}")
    Call<Void> deletePatient(@Path("id") Long id);

    @GET("patients/{patientId}/prescriptions")
    Call<List<Prescription>> getPrescriptions(@Path("patientId") Long patientId);

    @Multipart
    @POST("prescriptions")
    Call<Prescription> addPrescription(
            @Part("patientId") RequestBody patientId,
            @Part("medicineName") RequestBody medicineName,
            @Part("startDate") RequestBody startDate,
            @Part("durationDays") RequestBody durationDays,
            @Part("dosage") RequestBody dosage,
            @Part("instructions") RequestBody instructions,
            @Part MultipartBody.Part file
    );

    @GET("patients/{patientId}/reports")
    Call<List<Report>> getReports(@Path("patientId") Long patientId);

    @Multipart
    @POST("reports")
    Call<Report> uploadReport(
            @Part("patientId") RequestBody patientId,
            @Part("title") RequestBody title,
            @Part MultipartBody.Part file
    );
}
