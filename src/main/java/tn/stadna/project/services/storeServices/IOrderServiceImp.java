package tn.stadna.project.services.storeServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.repository.store.OrderRepo;

import java.util.List;
@Service
public class IOrderServiceImp implements IOrderService{
    @Autowired
    private OrderRepo orderRepository;

    @Override
    public Order addOrder(Order o) {
        return orderRepository.save(o);
    }

    @Override
    public Order updateOrder(Order o) {
        return orderRepository.save(o);
    }

    @Override
    public void deleteOrder(Long id) {
        orderRepository.deleteById(id);
    }

    @Override
    public List<Order> getAllOrders() {
        return orderRepository.findAllWithItems();
    }

    @Override
    public Order getOrderById(Long id) {
        return orderRepository.findByIdWithItems(id).orElse(null);
    }

    @Override
    public Order updateOrderStatus(Long id, Order.Status newStatus) {
        Order o = orderRepository.findByIdWithItems(id).orElse(null);
        if (o == null) {
            return null;
        }
        o.setStatus(newStatus);
        return orderRepository.save(o);
    }

}
