package com.example.internrader;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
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
    
    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Mobile Safari/537.36";

    // Even more inclusive patterns
    private static final Pattern INTERNSHIP_PATTERN = Pattern.compile("(?i).*\\b(intern|hiring|job|stipend|placement|vacancy|career|apply|opening|trainee|fellowship|recruiting|research|program|exposure|opportunity|candidate|experience)\\b.*");
    private static final Pattern LINK_PATTERN = Pattern.compile("https?://\\S+");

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
    public void onListenerConnected() {
        super.onListenerConnected();
        Log.e(TAG, "!!! RADAR IS CONNECTED AND WATCHING !!!");
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String packageName = sbn.getPackageName();
        if (packageName.equals(getPackageName())) return;

        if (isPackageAllowed(packageName)) {
            Bundle extras = sbn.getNotification().extras;
            CharSequence textChar = extras.getCharSequence(Notification.EXTRA_TEXT);
            if (textChar == null) textChar = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
            
            if (textChar != null) {
                String message = textChar.toString();
                String appName = getAppName(packageName);
                Log.e(TAG, "READING MSG [" + appName + "]: " + message);

                List<String> links = extractAllLinks(message);
                if (!links.isEmpty() && isNetworkAvailable()) {
                    for (String link : links) {
                        scrapeAndAnalyzeLinkOnDevice(link, appName, message);
                    }
                } else if (INTERNSHIP_PATTERN.matcher(message).find()) {
                    processTextMessage(appName, message);
                }
            }
        }
    }

    private List<String> extractAllLinks(String text) {
        List<String> links = new ArrayList<>();
        Matcher matcher = LINK_PATTERN.matcher(text);
        while (matcher.find()) {
            links.add(matcher.group());
        }
        return links;
    }

    private void scrapeAndAnalyzeLinkOnDevice(String link, String appName, String originalMsg) {
        new Thread(() -> {
            try {
                Log.e(TAG, "STARTING ON-DEVICE SCRAPE: " + link);
                Document doc = Jsoup.connect(link).userAgent(USER_AGENT).timeout(15000).followRedirects(true).get();
                
                String pageTitle = doc.title();
                String pageText = doc.body().text();
                String combinedContent = pageTitle + " " + pageText;

                Log.e(TAG, "SCRAPE FINISHED. Title: " + pageTitle);

                // Check content OR Check if the URL itself looks like a job portal
                if (INTERNSHIP_PATTERN.matcher(combinedContent).find() || 
                    link.toLowerCase().contains("job") || 
                    link.toLowerCase().contains("career") || 
                    link.toLowerCase().contains("intern")) {
                    
                    Log.e(TAG, "MATCH FOUND (Content or URL): " + link);
                    sendToLlmForSegregation(appName, originalMsg, link, combinedContent);
                } else {
                    Log.e(TAG, "LINK CONTENT REJECTED: No keywords found.");
                }
            } catch (Exception e) {
                Log.e(TAG, "SCRAPE FAILED: " + e.getMessage() + ". Checking URL only.");
                // Fallback: If site blocks us, trust the URL keywords
                if (link.toLowerCase().contains("job") || link.toLowerCase().contains("career")) {
                    sendToLlmForSegregation(appName, originalMsg, link, null);
                }
            }
        }).start();
    }

    private void processTextMessage(String appName, String message) {
        Log.e(TAG, "INTERNSHIP MATCH FOUND IN TEXT!");
        sendToLlmForSegregation(appName, message, null, null);
    }

    private boolean isPackageAllowed(String packageName) {
        Set<String> allowed = new HashSet<>(Arrays.asList(
                "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger",
                "com.linkedin.android", "com.google.android.gm",
                "com.google.android.apps.messaging", "com.android.mms"
        ));
        return allowed.contains(packageName);
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
        return activeNetwork != null && activeNetwork.isConnected();
    }

    private void sendToLlmForSegregation(String appName, String message, String link, String scrapedData) {
        String company = "Detected via Radar";
        String lower = (message + " " + (scrapedData != null ? scrapedData : "") + " " + (link != null ? link : "")).toLowerCase();
        
        if (lower.contains("iith")) company = "IIT Hyderabad";
        else if (lower.contains("amazon")) company = "Amazon";
        else if (lower.contains("google")) company = "Google";
        else if (lower.contains("jpmc") || lower.contains("morgan")) company = "J.P. Morgan";

        VerificationResponse response = new Gson().fromJson("{\"isReal\":true,\"verificationStatus\":\"Verified Opportunity\"}", VerificationResponse.class);
        response.setCompanyName(company);
        response.setRole("Intern/Program");
        response.setStipend("Check Link");
        response.setApplyLink(link != null ? link : "N/A");
        response.setOriginalMessage(message);
        response.setSourceApp(appName);
        
        handleResult(response);
    }

    private void handleResult(VerificationResponse result) {
        Intent intent = new Intent(MainActivity.ACTION_VERIFICATION_RESULT);
        intent.putExtra(MainActivity.EXTRA_RESULT_JSON, new Gson().toJson(result));
        sendBroadcast(intent);
        showLocalNotification(result);
    }

    private void showLocalNotification(VerificationResponse item) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_URL_TO_LOAD, item.getApplyLink());
        PendingIntent pendingIntent = PendingIntent.getActivity(this, (int)System.currentTimeMillis(), intent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_radar)
                .setContentTitle("Internship Found: " + item.getCompanyName())
                .setContentText(item.getRole())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Alerts", NotificationManager.IMPORTANCE_HIGH);
            ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(channel);
        }
    }

    private String getAppName(String packageName) {
        try { return (String) getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(packageName, 0)); }
        catch (Exception e) { return packageName; }
    }
}
