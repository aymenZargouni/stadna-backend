package tn.stadna.project.services;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.Booking;
import tn.stadna.project.repository.BookingRepository;

@Service
public class PaymentService {

    @Value("${stripe.api.key}")
    private String stripeApiKey;

    private final BookingRepository bookingRepository;
    private final BookingService bookingService;

    public PaymentService(BookingRepository bookingRepository, BookingService bookingService) {
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
    }

    public String createCheckoutSession(Long bookingId) throws StripeException {
        Stripe.apiKey = stripeApiKey;

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        if (!"PENDING".equals(booking.getStatus().toUpperCase())) {
            throw new IllegalArgumentException("Booking is not in a PENDING state.");
        }

        // Convert double price to Long amount in cents
        long amountInCents = (long) (booking.getTotalPrice() * 100);

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl("http://localhost:4200/payment/success?session_id={CHECKOUT_SESSION_ID}&booking_id=" + bookingId)
                .setCancelUrl("http://localhost:4200/payment/cancel")
                .addLineItem(
                        SessionCreateParams.LineItem.builder()
                                .setQuantity(1L)
                                .setPriceData(
                                        SessionCreateParams.LineItem.PriceData.builder()
                                                .setCurrency("usd")
                                                .setUnitAmount(amountInCents)
                                                .setProductData(
                                                        SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                .setName("Stadium Reservation")
                                                                .setDescription("Date: " + booking.getBookingDate().toString() + " | Time: " + booking.getStartTime().toString())
                                                                .build())
                                                .build())
                                .build())
                .build();

        Session session = Session.create(params);
        return session.getUrl();
    }

    public boolean verifySession(String sessionId, Long bookingId) throws StripeException {
        Stripe.apiKey = stripeApiKey;
        Session session = Session.retrieve(sessionId);

        // Check if the payment status is paid
        if ("paid".equals(session.getPaymentStatus())) {
            bookingService.confirmBooking(bookingId);
            return true;
        }

        return false;
    }
}
