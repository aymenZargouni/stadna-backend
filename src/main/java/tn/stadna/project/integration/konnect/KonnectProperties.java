package tn.stadna.project.integration.konnect;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "konnect")
public class KonnectProperties {

    private boolean enabled = false;
    private String baseUrl = "https://api.konnect.network/api/v2";
    private String apiKey = "";
    private String walletId = "";
    private String webhookUrl = "";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getWalletId() {
        return walletId;
    }

    public void setWalletId(String walletId) {
        this.walletId = walletId;
    }

    public String getWebhookUrl() {
        return webhookUrl;
    }

    public void setWebhookUrl(String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }

    public boolean isConfigured() {
        return enabled
                && apiKey != null && !apiKey.isBlank()
                && walletId != null && !walletId.isBlank();
    }
}
