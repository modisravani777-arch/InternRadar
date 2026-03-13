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
    private String originalMessage;
    private String sourceApp;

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

    public void setIsReal(boolean isReal) { this.isReal = isReal; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public void setDetails(String details) { this.details = details; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public void setRole(String role) { this.role = role; }
    public void setStipend(String stipend) { this.stipend = stipend; }
    public void setApplyLink(String applyLink) { this.applyLink = applyLink; }
    public void setDeadline(String deadline) { this.deadline = deadline; }
    public void setOriginalMessage(String originalMessage) { this.originalMessage = originalMessage; }
    public void setSourceApp(String sourceApp) { this.sourceApp = sourceApp; }
}
