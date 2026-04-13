package tn.stadna.project.controller.StoreManagement;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.entities.store.Wishlist;
import tn.stadna.project.repository.store.WishlistRepo;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.storeServices.IProductService;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/wishlist")
@CrossOrigin(origins = "http://localhost:4200")
public class WishlistController {

    private final WishlistRepo wishlistRepository;
    private final UserRepository userRepository;
    private final IProductService productService;

    public WishlistController(WishlistRepo wishlistRepository,
                              UserRepository userRepository,
                              IProductService productService) {
        this.wishlistRepository = wishlistRepository;
        this.userRepository = userRepository;
        this.productService = productService;
    }

    private User getUser(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String username = auth.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    @GetMapping
    public ResponseEntity<List<Product>> getWishlist(Authentication auth) {
        User user = getUser(auth);
        List<Product> products = wishlistRepository.findByUser_Id(user.getId())
                .stream()
                .map(Wishlist::getProduct)
                .collect(Collectors.toList());
        return ResponseEntity.ok(products);
    }

    @PostMapping("/add")
    public ResponseEntity<String> addToWishlist(
            @RequestParam Long productId,
            Authentication auth) {
        User user = getUser(auth);

        if (wishlistRepository.existsByUser_IdAndProduct_Id(user.getId(), productId)) {
            return ResponseEntity.ok("Already in wishlist");
        }

        Product product = productService.getProductById(productId);
        wishlistRepository.save(new Wishlist(user, product));
        return ResponseEntity.ok("Added to wishlist");
    }

    @DeleteMapping("/remove")
    public ResponseEntity<String> removeFromWishlist(
            @RequestParam Long productId,
            Authentication auth) {
        User user = getUser(auth);
        wishlistRepository.deleteWishlistRow(user.getId(), productId);
        return ResponseEntity.ok("Removed from wishlist");
    }

    @GetMapping("/check")
    public ResponseEntity<Boolean> check(
            @RequestParam Long productId,
            Authentication auth) {
        User user = getUser(auth);
        return ResponseEntity.ok(
                wishlistRepository.existsByUser_IdAndProduct_Id(user.getId(), productId)
        );
    }
}