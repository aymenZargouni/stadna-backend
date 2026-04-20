package tn.stadna.project.repository.store;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.store.Order;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepo extends JpaRepository<Order, Long> {

    Optional<Order> findFirstByUserIdAndStatusOrderByIdDesc(String userId, Order.Status status);

    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.orderItems oi
            LEFT JOIN FETCH oi.product p
            LEFT JOIN FETCH p.category
            """)
    List<Order> findAllWithItems();

    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.orderItems oi
            LEFT JOIN FETCH oi.product p
            LEFT JOIN FETCH p.category
            WHERE o.id = :id
            """)
    Optional<Order> findByIdWithItems(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.orderItems oi
            LEFT JOIN FETCH oi.product p
            WHERE o.status = tn.stadna.project.entities.store.Order$Status.CART
              AND (o.updatedAt IS NULL OR o.updatedAt < :cutoff)
            """)
    List<Order> findExpiredCarts(@Param("cutoff") Instant cutoff);

    @Query("""
            SELECT DISTINCT o FROM Order o
            LEFT JOIN FETCH o.orderItems oi
            LEFT JOIN FETCH oi.product p
            LEFT JOIN FETCH p.category
            WHERE o.userId = :userId AND o.status <> tn.stadna.project.entities.store.Order$Status.CART
            ORDER BY o.id DESC
            """)
    List<Order> findByUserIdNonCart(@Param("userId") String userId);
}
