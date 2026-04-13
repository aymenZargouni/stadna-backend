package tn.stadna.project.integration.konnect;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record KonnectInitPaymentRequest(
        String receiverWalletId,
        String token,
        Long amount,
        String type,
        String description,
        List<String> acceptedPaymentMethods,
        Integer lifespan,
        Boolean checkoutForm,
        Boolean addPaymentFeesToAmount,
        String orderId,
        String webhook,
        String theme
) {}
