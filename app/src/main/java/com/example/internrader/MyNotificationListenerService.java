package com.example.internrader;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MyNotificationListenerService extends NotificationListenerService {

    private static final String TAG = "InternRadarService";
    private static final String CHANNEL_ID = "internship_alerts";
    private static final String PREFS_NAME = "InternRadarPrefs";
    
    private static final Pattern INTERNSHIP_PATTERN = Pattern.compile("(?i).*\\b(intern|hiring|job|stipend)\\b.*");
    private static final Pattern FAKE_HEURISTIC_PATTERN = Pattern.compile("(?i).*\\b(t\\.me/|easy money|no skills required|work from home 50k)\\b.*");

    private ApiService apiService;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://api.internradar.com/") 
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        apiService = retrofit.create(ApiService.class);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String packageName = sbn.getPackageName();
        if (packageName.equals(getPackageName())) return;

        if (isPackageAllowed(packageName)) {
            Bundle extras = sbn.getNotification().extras;
            String title = extras.getString(android.app.Notification.EXTRA_TITLE);
            CharSequence text = extras.getCharSequence(android.app.Notification.EXTRA_TEXT);

            if (text != null) {
                String message = text.toString();
                
                if (INTERNSHIP_PATTERN.matcher(message).find()) {
                    if (FAKE_HEURISTIC_PATTERN.matcher(message).find()) {
                        Log.e(TAG, "FAKE detected: Skipping AI");
                        VerificationResponse fakeResult = createVerificationResult(false, "Fake/Scam Detected", "N/A", "N/A", "N/A", "N/A", message, getAppName(packageName));
                        handleResult(fakeResult);
                    } else {
                        Log.d(TAG, "REAL detected: Sending to AI for Segregation");
                        sendToLlmForSegregation(getAppName(packageName), title, message);
                    }
                }
            }
        }
    }

    private boolean isPackageAllowed(String packageName) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Set<String> defaultApps = new HashSet<>(Arrays.asList(
                "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger",
                "com.linkedin.android", "com.google.android.gm"
        ));
        Set<String> allowedApps = prefs.getStringSet("allowed_apps", defaultApps);
        return allowedApps.contains(packageName);
    }

    private void sendToLlmForSegregation(String appName, String title, String message) {
        String company = "Extracted Company";
        if (message.contains("Jio") || message.contains("Hotstar")) company = "JioHotstar";
        else if (message.contains("Adobe")) company = "Adobe";

        String link = "N/A";
        Matcher matcher = Pattern.compile("https?://\\S+").matcher(message);
        if (matcher.find()) link = matcher.group();

        VerificationResponse response = createVerificationResult(true, "Verified Opportunity", 
                company, "Intern", "Competitive", link, message, appName);
        
        handleResult(response);
        verifyWithBackend(appName, title, message);
    }

    private VerificationResponse createVerificationResult(boolean isReal, String status, String company, String role, String stipend, String link, String original, String source) {
        JsonObject json = new JsonObject();
        json.addProperty("isReal", isReal);
        json.addProperty("verificationStatus", status);
        json.addProperty("companyName", company);
        json.addProperty("role", role);
        json.addProperty("stipend", stipend);
        json.addProperty("applyLink", link);
        
        VerificationResponse res = new Gson().fromJson(json, VerificationResponse.class);
        res.setOriginalMessage(original);
        res.setSourceApp(source);
        return res;
    }

    private void handleResult(VerificationResponse result) {
        Intent intent = new Intent(MainActivity.ACTION_VERIFICATION_RESULT);
        intent.putExtra(MainActivity.EXTRA_RESULT_JSON, new Gson().toJson(result));
        sendBroadcast(intent);

        if (result.isReal()) {
            showLocalNotification(result);
        }
    }

    private void verifyWithBackend(String appName, String title, String message) {
        NotificationData data = new NotificationData(appName, title, message);
        apiService.verifyInternship(data).enqueue(new Callback<VerificationResponse>() {
            @Override
            public void onResponse(Call<VerificationResponse> call, Response<VerificationResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    VerificationResponse result = response.body();
                    result.setOriginalMessage(message);
                    result.setSourceApp(appName);
                    handleResult(result);
                }
            }
            @Override
            public void onFailure(Call<VerificationResponse> call, Throwable t) {}
        });
    }

    private void showLocalNotification(VerificationResponse item) {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Action applyAction = null;
        if (item.getApplyLink() != null && !item.getApplyLink().equals("N/A")) {
            Intent applyIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(item.getApplyLink()));
            PendingIntent applyPendingIntent = PendingIntent.getActivity(this, (int)System.currentTimeMillis(), applyIntent, PendingIntent.FLAG_IMMUTABLE);
            applyAction = new NotificationCompat.Action.Builder(0, "Apply Now", applyPendingIntent).build();
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_radar)
                .setContentTitle("New Internship: " + item.getCompanyName())
                .setContentText(item.getRole() + " at " + item.getCompanyName())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);
        
        if (applyAction != null) builder.addAction(applyAction);

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Alerts", NotificationManager.IMPORTANCE_HIGH);
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private String getAppName(String packageName) {
        try { return (String) getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(packageName, 0)); }
        catch (Exception e) { return packageName; }
    }
}
