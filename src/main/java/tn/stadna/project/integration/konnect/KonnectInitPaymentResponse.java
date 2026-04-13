package tn.stadna.project.integration.konnect;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record KonnectInitPaymentResponse(
        String payUrl,
        String paymentRef
) {}
