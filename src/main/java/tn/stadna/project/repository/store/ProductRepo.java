package tn.stadna.project.repository.store;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.store.Product;

import java.util.List;

@Repository
public interface ProductRepo extends JpaRepository<Product, Long> {

    @Query("""
            SELECT p FROM Product p
            WHERE p.available = true
              AND p.nbInStore IS NOT NULL
              AND p.nbInStore >= 1
              AND p.nbInStore <= :threshold
            ORDER BY p.nbInStore ASC
            """)
    List<Product> findLowStockUpTo(@Param("threshold") int threshold);

    @Query("""
            SELECT p FROM Product p
            WHERE p.available = false
               OR p.nbInStore IS NULL
               OR p.nbInStore <= 0
            ORDER BY p.name ASC
            """)
    List<Product> findOutOfStockOrUnavailable();

    /** Front-store listing: admin-enabled only; out-of-stock (qty 0) still listed */
    @Query("""
            SELECT p FROM Product p
            WHERE p.available = true
            ORDER BY p.name ASC
            """)
    List<Product> findCatalogVisible();
}
