package tn.stadna.project.controller.admin;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.stadna.project.controller.StoreManagement.dto.InventoryAlertsResponse;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.repository.store.ProductRepo;

import java.util.List;

@RestController
@RequestMapping("/api/admin/store")
@CrossOrigin(origins = "http://localhost:4200")
public class AdminStoreInventoryController {

    private final ProductRepo productRepo;

    public AdminStoreInventoryController(ProductRepo productRepo) {
        this.productRepo = productRepo;
    }

    @GetMapping("/inventory-alerts")
    @PreAuthorize("hasRole('ADMIN')")
    public InventoryAlertsResponse inventoryAlerts(@RequestParam(defaultValue = "5") int threshold) {
        int t = Math.max(1, Math.min(threshold, 999));
        List<Product> low = productRepo.findLowStockUpTo(t);
        List<Product> out = productRepo.findOutOfStockOrUnavailable();
        return new InventoryAlertsResponse(t, low.size(), out.size(), low, out);
    }
}
