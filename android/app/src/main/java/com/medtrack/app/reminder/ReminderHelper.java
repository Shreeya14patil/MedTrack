package com.medtrack.app.reminder;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public class ReminderHelper {

    private static final String REMINDER_WORK_TAG = "MEDTRACK_REMINDER_WORK";

    public static void scheduleDailyReminder(Context context) {
        // Build daily background check
        PeriodicWorkRequest reminderRequest = new PeriodicWorkRequest.Builder(
                MedicineReminderWorker.class,
                24, TimeUnit.HOURS
        )
                .addTag(REMINDER_WORK_TAG)
                .build();

        // Enqueue unique periodic work to ensure only one instance is active
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "MedicineReminderWork",
                ExistingPeriodicWorkPolicy.KEEP,
                reminderRequest
        );
    }

    public static void cancelReminders(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork("MedicineReminderWork");
    }
}
