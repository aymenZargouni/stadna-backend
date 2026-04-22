package tn.stadna.project.services.storeServices;

import org.springframework.stereotype.Service;
import tn.stadna.project.controller.StoreManagement.dto.PaymentInit;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.integration.konnect.KonnectPaymentService;
import tn.stadna.project.integration.konnect.KonnectPaymentSession;
import tn.stadna.project.integration.konnect.KonnectProperties;
import tn.stadna.project.repository.store.OrderRepo;

import java.util.List;
import java.util.Map;

@Service
public class PaymentPreparationService {

    private final KonnectProperties konnectProperties;
    private final KonnectPaymentService konnectPaymentService;
    private final OrderRepo orderRepo;

    public PaymentPreparationService(
            KonnectProperties konnectProperties,
            KonnectPaymentService konnectPaymentService,
            OrderRepo orderRepo) {
        this.konnectProperties = konnectProperties;
        this.konnectPaymentService = konnectPaymentService;
        this.orderRepo = orderRepo;
    }

    public PaymentInit prepare(String paymentMethod, Order order) {
        if (paymentMethod == null) return null;
        String m = paymentMethod.trim().toUpperCase();
        return switch (m) {
            case "CARD" -> prepareCard(order);
            case "EDINAR" -> prepareEdinar(order);
            default -> null;
        };
    }

    private PaymentInit prepareCard(Order order) {
        if (!konnectProperties.isConfigured()) {
            return notConfigured("CARD", order);
        }
        KonnectPaymentSession session = konnectPaymentService.initPayment(order, List.of("bank_card"));
        return persistRefAndBuild("CARD", order, session);
    }

    private PaymentInit prepareEdinar(Order order) {
        if (!konnectProperties.isConfigured()) {
            return notConfigured("EDINAR", order);
        }
        KonnectPaymentSession session = konnectPaymentService.initPayment(order, List.of("e-DINAR"));
        return persistRefAndBuild("EDINAR", order, session);
    }

    private PaymentInit persistRefAndBuild(String provider, Order order, KonnectPaymentSession session) {
        if (session.paymentRef() != null && !session.paymentRef().isBlank()) {
            order.setKonnectPaymentRef(session.paymentRef());
            orderRepo.save(order);
        }
        return new PaymentInit(
                provider,
                "READY",
                reference(order),
                order.getTotalPrice(),
                "TND",
                session.payUrl(),
                null,
                session.paymentRef()
        );
    }

    private static PaymentInit notConfigured(String provider, Order order) {
        return new PaymentInit(
                provider,
                "NOT_CONFIGURED",
                reference(order),
                order != null ? order.getTotalPrice() : null,
                "TND",
                null,
                Map.of(
                        "hint", "Set konnect.enabled=true and konnect.api-key / konnect.wallet-id (env or application-local.properties)"
                )
        );
    }

    private static String reference(Order order) {
        if (order == null || order.getId() == null) return "ORDER-?";
        return "ORDER-" + order.getId();
    }
}
