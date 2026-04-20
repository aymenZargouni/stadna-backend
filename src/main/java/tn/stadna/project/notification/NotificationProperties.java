package tn.stadna.project.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notifications")
public class NotificationProperties {

    /**
     * When true and spring.mail host is configured, sends real email.
     */
    private boolean emailEnabled = false;

    private String mailFrom = "noreply@stadna.local";

    /** Fallback for order + stock emails when user lookup fails */
    private String adminEmail = "";

    /** Optional SMS for admin stock alerts */
    private String adminPhone = "";

    /** Optional SMS for order updates (shipped/delivered) — uses order recipient phone if set */
    private boolean smsForOrdersEnabled = true;

    /** Log SMS payloads when no gateway configured */
    private boolean smsLogOnly = true;

    private int lowStockThreshold = 5;

    public boolean isEmailEnabled() {
        return emailEnabled;
    }

    public void setEmailEnabled(boolean emailEnabled) {
        this.emailEnabled = emailEnabled;
    }

    public String getMailFrom() {
        return mailFrom;
    }

    public void setMailFrom(String mailFrom) {
        this.mailFrom = mailFrom;
    }

    public String getAdminEmail() {
        return adminEmail;
    }

    public void setAdminEmail(String adminEmail) {
        this.adminEmail = adminEmail;
    }

    public String getAdminPhone() {
        return adminPhone;
    }

    public void setAdminPhone(String adminPhone) {
        this.adminPhone = adminPhone;
    }

    public boolean isSmsForOrdersEnabled() {
        return smsForOrdersEnabled;
    }

    public void setSmsForOrdersEnabled(boolean smsForOrdersEnabled) {
        this.smsForOrdersEnabled = smsForOrdersEnabled;
    }

    public boolean isSmsLogOnly() {
        return smsLogOnly;
    }

    public void setSmsLogOnly(boolean smsLogOnly) {
        this.smsLogOnly = smsLogOnly;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public void setLowStockThreshold(int lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
    }
}
