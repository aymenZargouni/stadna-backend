package tn.stadna.project.controller;

import com.stripe.exception.StripeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.services.PaymentService;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "http://localhost:4200")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-checkout-session/{bookingId}")
    public ResponseEntity<Map<String, String>> createCheckoutSession(@PathVariable Long bookingId) {
        try {
            String checkoutUrl = paymentService.createCheckoutSession(bookingId);
            Map<String, String> response = new HashMap<>();
            response.put("url", checkoutUrl);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (StripeException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Payment service error: " + e.getMessage()));
        }
    }

    @PostMapping("/verify-session")
    public ResponseEntity<Map<String, Object>> verifySession(@RequestParam String sessionId, @RequestParam Long bookingId) {
        try {
            boolean isSuccessful = paymentService.verifySession(sessionId, bookingId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", isSuccessful);
            return ResponseEntity.ok(response);
        } catch (StripeException e) {
             return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("success", false, "error", "Payment verification error: " + e.getMessage()));
        }
    }
}
