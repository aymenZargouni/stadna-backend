package tn.stadna.project.services.storeServices;

import tn.stadna.project.entities.store.Order;

import java.util.List;

public interface IOrderService {
    Order addOrder(Order o);
    Order updateOrder(Order o);
    void deleteOrder(Long id);
    List<Order> getAllOrders();
    Order getOrderById(Long id);

    /** Updates status without dropping line items (loads order with items first). */
    Order updateOrderStatus(Long id, Order.Status newStatus);
}
