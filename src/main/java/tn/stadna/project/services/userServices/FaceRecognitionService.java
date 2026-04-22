package tn.stadna.project.services.userServices;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FaceRecognitionService {

    public static final int DESCRIPTOR_DIMENSION = 128;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final double distanceThreshold;

    public FaceRecognitionService(@Value("${app.face-login.distance-threshold:0.55}") double distanceThreshold) {
        this.distanceThreshold = distanceThreshold;
    }

    public void validateDescriptor(List<Double> descriptor) {
        if (descriptor == null || descriptor.size() != DESCRIPTOR_DIMENSION) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "descriptor must contain exactly " + DESCRIPTOR_DIMENSION + " numbers (face-api.js face print)");
        }
        for (Double v : descriptor) {
            if (v == null || Double.isNaN(v) || Double.isInfinite(v)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "descriptor contains invalid numbers");
            }
        }
    }

    public String serializeDescriptor(List<Double> descriptor) {
        validateDescriptor(descriptor);
        try {
            return objectMapper.writeValueAsString(descriptor);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store face data");
        }
    }

    public double[] toPrimitiveArray(List<Double> descriptor) {
        validateDescriptor(descriptor);
        double[] out = new double[DESCRIPTOR_DIMENSION];
        for (int i = 0; i < DESCRIPTOR_DIMENSION; i++) {
            out[i] = descriptor.get(i);
        }
        return out;
    }

    public double[] parseStoredJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            List<Double> list = objectMapper.readValue(json, new TypeReference<>() {});
            if (list == null || list.size() != DESCRIPTOR_DIMENSION) {
                return null;
            }
            return toPrimitiveArray(list);
        } catch (Exception e) {
            return null;
        }
    }

    public double euclideanDistance(double[] a, double[] b) {
        if (a == null || b == null || a.length != b.length) {
            throw new IllegalArgumentException();
        }
        double sum = 0;
        for (int i = 0; i < a.length; i++) {
            double d = a[i] - b[i];
            sum += d * d;
        }
        return Math.sqrt(sum);
    }

    /**
     * @return true if candidate matches stored embedding within threshold (lower distance = more similar).
     */
    public boolean matchesCandidate(double[] candidate, String storedDescriptorJson) {
        double[] stored = parseStoredJson(storedDescriptorJson);
        if (stored == null) {
            return false;
        }
        double dist = euclideanDistance(candidate, stored);
        return dist <= distanceThreshold;
    }

    public double getDistanceThreshold() {
        return distanceThreshold;
    }
}
