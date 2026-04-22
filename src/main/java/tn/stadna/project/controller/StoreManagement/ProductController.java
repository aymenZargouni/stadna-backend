package tn.stadna.project.controller.StoreManagement;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.services.storeServices.IProductService;

import java.util.List;

@RestController
@AllArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name= "Gestion des produits",description = "Crud des produits")
@RequestMapping("/api/products")

public class ProductController {

    private IProductService productService;

    @PostMapping("/addProduct")
    public Product addProduct(@RequestBody Product p) {
        return productService.addProduct(p);
    }

    @PutMapping("/updateProduct/{id}")
    public Product updateProduct(@PathVariable Long id, @RequestBody Product p) {
        p.setId(id);
        return productService.updateProduct(p);
    }

    @DeleteMapping("/deleteProduct/{id}")
    public void deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
    }

    @GetMapping("/getAllProducts")
    public List<Product> getAllProducts() {
        return productService.getAllProducts();
    }

    /** Public storefront: products marked available (excludes admin-disabled); out-of-stock included */
    @GetMapping("/catalog")
    public List<Product> getCatalog() {
        return productService.getCatalogProducts();
    }

    @GetMapping("/getProductById/{id}")
    public Product getProductById(@PathVariable Long id) {
        return productService.getProductById(id);
    }
}
