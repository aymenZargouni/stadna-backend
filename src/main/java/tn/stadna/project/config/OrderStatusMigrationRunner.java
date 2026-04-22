package tn.stadna.project.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Maps legacy VARCHAR status values after enum expansion (PENDING→PLACED, COMPLETED→DELIVERED).
 */
@Component
@Order(0)
public class OrderStatusMigrationRunner implements ApplicationRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        entityManager.createNativeQuery("UPDATE orders SET status = 'PLACED' WHERE status = 'PENDING'").executeUpdate();
        entityManager.createNativeQuery("UPDATE orders SET status = 'DELIVERED' WHERE status = 'COMPLETED'").executeUpdate();
        entityManager.createNativeQuery("UPDATE orders SET status = 'PREPARING' WHERE status = 'SHIPPED'").executeUpdate();
    }
}
