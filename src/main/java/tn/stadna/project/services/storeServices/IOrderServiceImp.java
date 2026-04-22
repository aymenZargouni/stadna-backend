package tn.stadna.project.services.storeServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.store.Order;
import tn.stadna.project.notification.OrderNotificationService;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.repository.store.OrderRepo;

import java.util.List;

@Service
public class IOrderServiceImp implements IOrderService {
    @Autowired
    private OrderRepo orderRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderNotificationService orderNotificationService;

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
    public List<Order> listNonCartForUser(String userId) {
        return orderRepository.findByUserIdNonCart(userId);
    }

    @Override
    public Order getOrderForViewer(Long id, String username, boolean admin) {
        Order o = orderRepository.findByIdWithItems(id).orElse(null);
        if (o == null) {
            return null;
        }
        if (admin) {
            return o;
        }
        User u = userRepository.findByUsername(username).orElse(null);
        if (u == null) {
            return null;
        }
        String uid = String.valueOf(u.getId());
        if (o.getUserId() != null && o.getUserId().equals(uid)) {
            return o;
        }
        return null;
    }

    @Override
    @Transactional
    public Order updateOrderStatus(Long id, Order.Status newStatus) {
        Order o = orderRepository.findByIdWithItems(id).orElse(null);
        if (o == null) {
            return null;
        }
        Order.Status old = o.getStatus();
        if (!OrderStatusRules.canTransition(old, newStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Invalid status transition: " + old + " -> " + newStatus);
        }
        o.setStatus(newStatus);
        Order saved = orderRepository.save(o);
        orderNotificationService.onStatusChanged(saved, old);
        return saved;
    }
}
