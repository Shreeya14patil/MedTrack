package com.medtrack.app.api;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    // Isolated preferences dedicated to server configuration so logout clears never erase it
    private static final String PREF_SERVER_CONFIG = "MedTrackServerPrefs";
    private static final String LEGACY_PREF_NAME = "MedTrackPrefs";
    private static final String KEY_SERVER_IP = "server_ip";
    public static final String DEFAULT_IP = "10.0.2.2"; // Standard emulator address for PC localhost
    
    private static Retrofit retrofit = null;
    private static String activeIp = null;

    public static synchronized ApiService getApiService(Context context) {
        String savedIp = getServerIp(context);
        
        // Recreate Retrofit instance if the IP address has changed or not yet initialized
        if (retrofit == null || !savedIp.equals(activeIp)) {
            activeIp = savedIp;
            String baseUrl = "http://" + activeIp + ":8080/api/";
            
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(logging)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .addConverterFactory(GsonConverterFactory.create())
                    .client(client)
                    .build();
        }
        return retrofit.create(ApiService.class);
    }

    public static void setServerIp(Context context, String ip) {
        if (ip == null) return;
        String cleanIp = sanitizeIp(ip);

        // Persist to isolated server config preferences
        SharedPreferences serverPrefs = context.getSharedPreferences(PREF_SERVER_CONFIG, Context.MODE_PRIVATE);
        serverPrefs.edit().putString(KEY_SERVER_IP, cleanIp).apply();

        // Invalidate active instance so changes take effect immediately
        activeIp = cleanIp;
        retrofit = null;
    }

    public static String getServerIp(Context context) {
        // 1. Check dedicated server config preferences
        SharedPreferences serverPrefs = context.getSharedPreferences(PREF_SERVER_CONFIG, Context.MODE_PRIVATE);
        if (serverPrefs.contains(KEY_SERVER_IP)) {
            return serverPrefs.getString(KEY_SERVER_IP, DEFAULT_IP);
        }

        // 2. Migration fallback: check legacy preferences if set previously
        SharedPreferences legacyPrefs = context.getSharedPreferences(LEGACY_PREF_NAME, Context.MODE_PRIVATE);
        if (legacyPrefs.contains(KEY_SERVER_IP)) {
            String legacyIp = legacyPrefs.getString(KEY_SERVER_IP, DEFAULT_IP);
            String cleanIp = sanitizeIp(legacyIp);
            serverPrefs.edit().putString(KEY_SERVER_IP, cleanIp).apply();
            return cleanIp;
        }

        return DEFAULT_IP;
    }

    private static String sanitizeIp(String input) {
        if (input == null) return DEFAULT_IP;
        String clean = input.trim();
        // Remove protocol
        if (clean.startsWith("http://")) {
            clean = clean.substring(7);
        } else if (clean.startsWith("https://")) {
            clean = clean.substring(8);
        }
        // Remove trailing path/slash
        int slashIdx = clean.indexOf('/');
        if (slashIdx != -1) {
            clean = clean.substring(0, slashIdx);
        }
        // Remove port (port 8080 is automatically appended)
        if (clean.contains(":")) {
            clean = clean.split(":")[0];
        }
        clean = clean.trim();
        return clean.isEmpty() ? DEFAULT_IP : clean;
    }

    /**
     * Reusable dialog to view/configure the backend server IPv4 address.
     */
    public static void showIpConfigDialog(Activity activity, Runnable onSaved) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle("Configure Server IP");
        builder.setMessage("Enter the IPv4 address of your laptop (e.g., from hotspot / Wi-Fi):\nBackend runs on port 8080.");

        final EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint("e.g. 192.168.43.50 or 10.0.2.2");
        input.setText(getServerIp(activity));
        input.setSelection(input.getText().length());

        // Container with padding for clean dialog layout
        FrameLayout container = new FrameLayout(activity);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        int marginPx = (int) (20 * activity.getResources().getDisplayMetrics().density);
        params.leftMargin = marginPx;
        params.rightMargin = marginPx;
        input.setLayoutParams(params);
        container.addView(input);
        builder.setView(container);

        builder.setPositiveButton("Save", (dialog, which) -> {
            String newIp = input.getText().toString();
            setServerIp(activity, newIp);
            String savedIp = getServerIp(activity);
            Toast.makeText(activity, "Server IP saved: " + savedIp, Toast.LENGTH_SHORT).show();
            if (onSaved != null) {
                onSaved.run();
            }
        });

        builder.setNeutralButton("Reset Default", (dialog, which) -> {
            setServerIp(activity, DEFAULT_IP);
            Toast.makeText(activity, "Server IP reset to: " + DEFAULT_IP, Toast.LENGTH_SHORT).show();
            if (onSaved != null) {
                onSaved.run();
            }
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }
}

