package tn.stadna.project.entities.store;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "orders")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;
    private Double totalPrice;
    private LocalDate date;
    @Enumerated(EnumType.STRING)
    private Status status;
    public enum Status{PENDING, COMPLETED, CANCELLED}
    private String paymentMethod;
    private String shippingAddress;  // livraison address
    private String recipientName;
    private String recipientPhone;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<OrderItem> orderItems;

}