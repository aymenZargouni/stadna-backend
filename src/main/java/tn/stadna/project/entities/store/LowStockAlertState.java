package tn.stadna.project.entities.store;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * One row per product while it is in a "low stock already notified" episode.
 * Removed when stock is back above threshold so the next dip can alert again.
 */
@Entity
@Table(name = "low_stock_alert_state")
@Getter
@Setter
@NoArgsConstructor
public class LowStockAlertState {

    @Id
    @Column(name = "product_id")
    private Long productId;

    @Column(nullable = false)
    private Instant notifiedAt;
}
