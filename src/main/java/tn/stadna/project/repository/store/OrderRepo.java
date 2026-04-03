package tn.stadna.project.repository.store;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.entities.store.OrderItem;

public interface OrderRepo extends JpaRepository<Order,Long> {
}
