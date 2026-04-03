package tn.stadna.project.services.storeServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.repository.store.ProductRepo;

import java.util.List;

@Service
public class IProductServiceIplementation implements IProductService {
    @Autowired
    private ProductRepo productRepository;

    @Override
    public Product addProduct(Product p) {
        return productRepository.save(p);
    }

    @Override
    public Product updateProduct(Product p) {
        return productRepository.save(p);
    }

    @Override
    public void deleteProduct(Long id) {
        productRepository.deleteById(id);
    }

    @Override
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    @Override
    public Product getProductById(Long id) {
        return productRepository.findById(id).orElse(null);
    }

}
