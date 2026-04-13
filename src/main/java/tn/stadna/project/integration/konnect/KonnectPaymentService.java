package tn.stadna.project.integration.konnect;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.store.Order;

import java.util.List;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
public class KonnectPaymentService {

    private final KonnectProperties props;
    private final RestClient restClient;

    public KonnectPaymentService(KonnectProperties props) {
        this.props = props;
        this.restClient = RestClient.builder()
                .baseUrl(trimTrailingSlash(props.getBaseUrl()))
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("x-api-key", props.getApiKey())
                .build();
    }

    /**
     * POST /payments/init-payment — amount in millimes for TND.
     */
    public KonnectPaymentSession initPayment(Order order, List<String> acceptedPaymentMethods) {
        if (order == null || order.getId() == null) {
            throw new ResponseStatusException(BAD_REQUEST, "Order must be persisted before payment init");
        }
        double totalDt = order.getTotalPrice() == null ? 0.0 : order.getTotalPrice();
        long millimes = Math.round(totalDt * 1000.0);
        if (millimes < 1) {
            throw new ResponseStatusException(BAD_REQUEST, "Order total is too small for payment");
        }

        String webhook = props.getWebhookUrl();
        if (webhook != null && webhook.isBlank()) {
            webhook = null;
        }

        KonnectInitPaymentRequest body = new KonnectInitPaymentRequest(
                props.getWalletId(),
                "TND",
                millimes,
                "immediate",
                "STADNA order #" + order.getId(),
                acceptedPaymentMethods,
                30,
                true,
                false,
                String.valueOf(order.getId()),
                webhook,
                "dark"
        );

        try {
            KonnectInitPaymentResponse res = restClient.post()
                    .uri("/payments/init-payment")
                    .body(body)
                    .retrieve()
                    .body(KonnectInitPaymentResponse.class);

            if (res == null || res.payUrl() == null || res.payUrl().isBlank()) {
                throw new ResponseStatusException(BAD_GATEWAY, "Konnect did not return a payment URL");
            }
            return new KonnectPaymentSession(res.payUrl(), res.paymentRef());
        } catch (RestClientException ex) {
            throw new ResponseStatusException(BAD_GATEWAY, "Konnect payment init failed", ex);
        }
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isEmpty()) return "";
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
