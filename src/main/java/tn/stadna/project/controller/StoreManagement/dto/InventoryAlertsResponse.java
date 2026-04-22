package tn.stadna.project.controller.StoreManagement.dto;

import tn.stadna.project.entities.store.Product;

import java.util.List;

public record InventoryAlertsResponse(
        int lowStockThreshold,
        int lowStockCount,
        int outOfStockCount,
        List<Product> lowStockProducts,
        List<Product> outOfStockProducts
) {}
