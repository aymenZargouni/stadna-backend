package tn.stadna.project.repository.store;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.store.LowStockAlertState;

public interface LowStockAlertStateRepository extends JpaRepository<LowStockAlertState, Long> {
}
