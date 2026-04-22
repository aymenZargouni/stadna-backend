package tn.stadna.project.services.userServices;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Calls optional FastAPI service (stadna-forum-sentiment) for post mood.
 * Uses {@link HttpURLConnection} with fixed Content-Length and raw UTF-8 bytes (no JSON).
 * JDK {@link java.net.http.HttpClient} can use {@code Expect: 100-continue} for larger bodies;
 * some ASGI servers mishandle that and the body arrives empty → FastAPI 400.
 */
@Component
public class ForumSentimentClient {

    private static final Logger log = LoggerFactory.getLogger(ForumSentimentClient.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 180_000;

    private final boolean enabled;
    private final String analyzeUri;

    public ForumSentimentClient(
            @Value("${forum.sentiment.enabled:false}") boolean enabled,
            @Value("${forum.sentiment.base-url:}") String baseUrl) {
        String trimmed = baseUrl == null ? "" : baseUrl.trim();
        boolean ok = enabled && !trimmed.isEmpty();
        if (enabled && trimmed.isEmpty()) {
            log.warn("forum.sentiment.enabled=true but forum.sentiment.base-url is empty; sentiment calls disabled");
        }
        this.enabled = ok;
        if (ok) {
            String base = trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
            this.analyzeUri = base + "/analyze";
        } else {
            this.analyzeUri = null;
        }
    }

    public Optional<ForumSentimentApiResponse> analyze(String text) {
        if (!enabled || analyzeUri == null) {
            return Optional.empty();
        }
        String payload = text == null ? "" : text;
        if (payload.length() > 8000) {
            payload = payload.substring(0, 8000);
        }
        if (payload.isBlank()) {
            return Optional.empty();
        }
        try {
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            HttpURLConnection conn = (HttpURLConnection) URI.create(analyzeUri).toURL().openConnection();
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setFixedLengthStreamingMode(bytes.length);
            conn.setRequestProperty("Content-Type", "text/plain; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
            }

            int code = conn.getResponseCode();
            String responseBody = readResponseBody(conn, code);
            if (code < 200 || code >= 300) {
                log.warn("Forum sentiment HTTP {}: {}", code, truncate(responseBody, 500));
                return Optional.empty();
            }
            ForumSentimentApiResponse body = JSON.readValue(responseBody, ForumSentimentApiResponse.class);
            return Optional.ofNullable(body);
        } catch (Exception e) {
            log.warn("Forum sentiment service unavailable: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private static String readResponseBody(HttpURLConnection conn, int code) throws IOException {
        InputStream is = code >= HttpURLConnection.HTTP_BAD_REQUEST ? conn.getErrorStream() : conn.getInputStream();
        if (is == null) {
            return "";
        }
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
