package tn.stadna.project.controller.StoreManagement.dto;

import tn.stadna.project.entities.store.Order;

public record CheckoutResponse(
        Order order,
        PaymentInit payment
) {}

