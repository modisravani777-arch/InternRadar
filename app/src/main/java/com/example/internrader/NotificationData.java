package com.example.internrader;

public class NotificationData {
    private String appName;
    private String title;
    private String message;

    public NotificationData(String appName, String title, String message) {
        this.appName = appName;
        this.title = title;
        this.message = message;
    }

    // Getters and Setters
    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
