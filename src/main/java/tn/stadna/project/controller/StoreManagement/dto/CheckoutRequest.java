package tn.stadna.project.controller.StoreManagement.dto;

public record CheckoutRequest(
        String shippingAddress,
        String recipientName,
        String recipientPhone,
        String paymentMethod
) {}
