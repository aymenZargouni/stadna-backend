package tn.stadna.project.entities.store;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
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

    /** Nullable so ddl-auto can add column to existing MySQL rows (NOT NULL + no default breaks on legacy data). */
    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column
    private Instant updatedAt;

    /**
     * Stored as VARCHAR so MySQL ENUM is not used (ENUM would reject new values like CART without ALTER).
     */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", length = 32, nullable = false)
    private Status status;
    private String paymentMethod;
    private String shippingAddress;  // livraison address
    private String recipientName;
    private String recipientPhone;

    /** Konnect (or other gateway) payment reference after init-payment */
    @Column(length = 64)
    private String konnectPaymentRef;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> orderItems;

    public enum Status {
        /** Open shopping cart (not placed yet) */
        CART,
        /** Checkout completed — order received */
        PLACED,
        CONFIRMED,
        PREPARING,
        DELIVERED,
        CANCELLED
    }

}