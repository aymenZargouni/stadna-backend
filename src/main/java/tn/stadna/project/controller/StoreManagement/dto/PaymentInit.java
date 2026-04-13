package tn.stadna.project.controller.StoreManagement.dto;

import java.util.Map;

/**
 * Placeholder response for online payment providers (Credit Card / E-Dinar).
 * This shape is stable so we can plug real provider APIs later.
 */
public record PaymentInit(
        String provider,          // "CARD" | "EDINAR"
        String state,             // "NOT_CONFIGURED" | "READY"
        String reference,         // internal reference (e.g., order id)
        Double amount,
        String currency,          // "TND"
        String redirectUrl,       // if provider is redirect-based
        Map<String, String> formFields, // if provider needs POST form fields
        String gatewayPaymentRef  // e.g. Konnect paymentRef
) {
    public PaymentInit(
            String provider,
            String state,
            String reference,
            Double amount,
            String currency,
            String redirectUrl,
            Map<String, String> formFields) {
        this(provider, state, reference, amount, currency, redirectUrl, formFields, null);
    }
}

