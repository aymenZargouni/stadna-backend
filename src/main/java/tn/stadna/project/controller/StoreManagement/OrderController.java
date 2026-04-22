package tn.stadna.project.controller.StoreManagement;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.storeServices.IOrderService;

import java.util.List;

@RestController
@AllArgsConstructor
@Tag(name = "Gestion des commandes", description = "Crud des commandes")
@CrossOrigin(origins = "http://localhost:4200")
@RequestMapping("/api/orders")
public class OrderController {
    private final IOrderService orderService;
    private final UserRepository userRepository;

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
    @PreAuthorize("hasRole('ADMIN')")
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
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteOrder(@PathVariable Long id) {
        orderService.deleteOrder(id);
    }

    @GetMapping("/getAllOrders")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Order> getAllOrders() {
        return orderService.getAllOrders();
    }

    @GetMapping("/mine")
    @PreAuthorize("isAuthenticated()")
    public List<Order> myOrders(Authentication auth) {
        User u = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return orderService.listNonCartForUser(String.valueOf(u.getId()));
    }

    @GetMapping("/getOrderById/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Order> getOrderById(@PathVariable Long id, Authentication auth) {
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        Order o = orderService.getOrderForViewer(id, auth.getName(), admin);
        if (o == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(o);
    }
}
