package tn.stadna.project.controller.StoreManagement;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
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
    public Order updateOrder(@RequestBody Order p) {
        return orderService.updateOrder(p);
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

