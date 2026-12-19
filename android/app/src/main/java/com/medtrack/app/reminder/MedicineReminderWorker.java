package com.medtrack.app.reminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.medtrack.app.activity.LoginActivity;
import com.medtrack.app.api.ApiService;
import com.medtrack.app.api.RetrofitClient;
import com.medtrack.app.model.Prescription;

import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import retrofit2.Response;

public class MedicineReminderWorker extends Worker {

    private static final String PREF_NAME = "MedTrackPrefs";
    private static final String KEY_USER_ID = "logged_in_user_id";
    private static final String CHANNEL_ID = "MEDTRACK_REMINDERS";

    public MedicineReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        long userId = prefs.getLong(KEY_USER_ID, -1);

        // If no patient user is currently logged in, stop reminder checks
        if (userId == -1) {
            return Result.success();
        }

        try {
            ApiService apiService = RetrofitClient.getApiService(context);
            Response<List<Prescription>> response = apiService.getPrescriptions(userId).execute();
            
            if (response.isSuccessful() && response.body() != null) {
                List<Prescription> prescriptions = response.body();
                LocalDate today = LocalDate.now();
                
                for (Prescription prescription : prescriptions) {
                    try {
                        LocalDate start = LocalDate.parse(prescription.getStartDate());
                        LocalDate end = start.plusDays(prescription.getDurationDays());
                        long daysLeft = ChronoUnit.DAYS.between(today, end);
                        
                        // Notify if medicine is ending in 3 or 4 days
                        if (daysLeft >= 1 && daysLeft <= 4) {
                            sendNotification(prescription.getMedicineName(), daysLeft);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
            return Result.retry(); // Retry work later if connection failed
        }

        return Result.success();
    }

    private void sendNotification(String medicineName, long daysLeft) {
        Context context = getApplicationContext();
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        // Android 8.0+ requires notification channels
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Medicine Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Reminds patient when medicine is ending soon");
            notificationManager.createNotificationChannel(channel);
        }

        // Tap notification opens app
        Intent intent = new Intent(context, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Medicine Ending Soon!")
                .setContentText("Your medicine \"" + medicineName + "\" ends in " + daysLeft + " days. Please refill.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        // Notify using a unique notification ID per medicine
        notificationManager.notify(medicineName.hashCode(), builder.build());
    }
}
