package com.example.internrader;

public class VerificationResponse {
    private boolean isReal;
    private String verificationStatus;
    private String details;
    
    private String companyName;
    private String role;
    private String stipend;
    private String applyLink;
    private String deadline;
    private String originalMessage; // Added to show full context
    private String sourceApp;       // Added to show which app it came from

    public boolean isReal() { return isReal; }
    public String getVerificationStatus() { return verificationStatus; }
    public String getDetails() { return details; }
    public String getCompanyName() { return companyName; }
    public String getRole() { return role; }
    public String getStipend() { return stipend; }
    public String getApplyLink() { return applyLink; }
    public String getDeadline() { return deadline; }
    public String getOriginalMessage() { return originalMessage; }
    public String getSourceApp() { return sourceApp; }

    public void setOriginalMessage(String originalMessage) { this.originalMessage = originalMessage; }
    public void setSourceApp(String sourceApp) { this.sourceApp = sourceApp; }
}
