package tn.stadna.project.services.storeServices.recommendation;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tn.stadna.project.services.storeServices.recommendation.dto.MlRecommendRequest;
import tn.stadna.project.services.storeServices.recommendation.dto.MlRecommendResponse;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class StoreMlClient {
    private final RestClient restClient;
    private final int retryMaxAttempts;

    public StoreMlClient(
            @Value("${store.recommendation.ml.base-url:http://localhost:5000}") String baseUrl,
            @Value("${store.recommendation.ml.timeout-ms:2500}") int timeoutMs,
            @Value("${store.recommendation.ml.retry-max-attempts:2}") int retryMaxAttempts
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMs);
        requestFactory.setReadTimeout(timeoutMs);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.retryMaxAttempts = Math.max(1, retryMaxAttempts);
    }

    public MlRecommendResponse recommend(MlRecommendRequest request) {
        RestClientException lastError = null;
        for (int attempt = 1; attempt <= retryMaxAttempts; attempt++) {
            try {
                MlRecommendResponse response = restClient.post()
                        .uri("/recommend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .body(MlRecommendResponse.class);
                if (response == null) {
                    log.warn("ML recommendation response is null for user={} attempt={}", request.user_id(), attempt);
                    continue;
                }
                return response;
            } catch (RestClientException ex) {
                lastError = ex;
                log.warn("ML recommend attempt {}/{} failed for user={} error={}",
                        attempt, retryMaxAttempts, request.user_id(), ex.toString());
            }
        }
        if (lastError != null) {
            throw lastError;
        }
        return new MlRecommendResponse(List.of());
    }

    public Map<String, Object> train() {
        Map<String, Object> response = restClient.post()
                .uri("/train")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(Map.of())
                .retrieve()
                .body(Map.class);
        return response == null ? Map.of("status", "unknown") : response;
    }
}
