package tn.stadna.project.controller.StoreManagement;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.services.storeServices.IOrderService;

import java.util.List;

@RestController
@AllArgsConstructor
@Tag(name= "Gestion des commandes",description = "Crud des commandes")
@CrossOrigin(origins = "http://localhost:4200")
@RequestMapping("/api/orders")
public class OrderController {
    private IOrderService orderService;

    @PostMapping("/addOrder")
    public Order addOrder(@RequestBody Order p) {
        return orderService.addOrder(p);
    }

    @PutMapping("updateOrder/{id}")
    public Order updateOrder(@PathVariable Long id, @RequestBody Order p) {
        p.setId(id);
        return orderService.updateOrder(p);
    }

    public record OrderStatusBody(Order.Status status) {
    }

    @PatchMapping("/updateOrderStatus/{id}")
    public ResponseEntity<Order> updateOrderStatus(@PathVariable Long id, @RequestBody OrderStatusBody body) {
        if (body == null || body.status() == null) {
            return ResponseEntity.badRequest().build();
        }
        Order updated = orderService.updateOrderStatus(id, body.status());
        if (updated == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("deleteOrder/{id}")
    public void deleteOrder(@PathVariable Long id) {
        orderService.deleteOrder(id);
    }

    @GetMapping("/getAllOrders")
    public List<Order> getAllOrders() {
        return orderService.getAllOrders();
    }

    @GetMapping("/getOrderById/{id}")
    public Order getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }
}

