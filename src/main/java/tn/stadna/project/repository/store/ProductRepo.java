package tn.stadna.project.repository.store;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.store.Product;
@Repository

public interface ProductRepo  extends JpaRepository<Product, Long> {
}
