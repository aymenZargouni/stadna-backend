package tn.stadna.project.services.storeServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.repository.store.OrderRepo;
import tn.stadna.project.repository.store.ProductRepo;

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
        return orderRepository.findAll();
    }

    @Override
    public Order getOrderById(Long id) {
        return orderRepository.findById(id).orElse(null);
    }

}
