package tn.stadna.project.controller.StoreManagement;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.controller.StoreManagement.dto.CartItemQuantityRequest;
import tn.stadna.project.controller.StoreManagement.dto.CheckoutRequest;
import tn.stadna.project.controller.StoreManagement.dto.CheckoutResponse;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.storeServices.CartService;

@RestController
@RequestMapping("/api/cart")
@CrossOrigin(origins = "http://localhost:4200")
public class CartController {

    private final CartService cartService;
    private final UserRepository userRepository;

    public CartController(CartService cartService, UserRepository userRepository) {
        this.cartService = cartService;
        this.userRepository = userRepository;
    }

    private User getUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private String userKey(User u) {
        return String.valueOf(u.getId());
    }

    @GetMapping
    public Order getCart(Authentication auth) {
        return cartService.getCart(userKey(getUser(auth)));
    }

    @GetMapping("/count")
    public ResponseEntity<Integer> cartCount(Authentication auth) {
        int n = cartService.cartItemCount(userKey(getUser(auth)));
        return ResponseEntity.ok(n);
    }

    @PostMapping("/items")
    public Order addItem(
            @RequestParam Long productId,
            @RequestParam(defaultValue = "1") int quantity,
            Authentication auth) {
        return cartService.addItem(userKey(getUser(auth)), productId, quantity);
    }

    @PutMapping("/items/{productId}")
    public Order updateItem(
            @PathVariable Long productId,
            @RequestBody CartItemQuantityRequest body,
            Authentication auth) {
        return cartService.updateItemQuantity(userKey(getUser(auth)), productId, body.quantity());
    }

    @DeleteMapping("/items/{productId}")
    public Order removeItem(@PathVariable Long productId, Authentication auth) {
        return cartService.removeItem(userKey(getUser(auth)), productId);
    }

    @PostMapping("/checkout")
    public CheckoutResponse checkout(@RequestBody CheckoutRequest body, Authentication auth) {
        return cartService.checkout(userKey(getUser(auth)), body);
    }
}
