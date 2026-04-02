package tn.stadna.project.services.storeServices;

import org.springframework.stereotype.Service;
import tn.stadna.project.entities.store.Product;

import java.util.List;
public interface IProductService {
    Product addProduct(Product p);
    Product updateProduct(Product p);
    void deleteProduct(Long id);
    List<Product> getAllProducts();
    Product getProductById(Long id);
}
