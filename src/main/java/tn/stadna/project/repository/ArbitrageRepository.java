package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.arbitrage;


import java.util.Optional;

public interface ArbitrageRepository extends JpaRepository<arbitrage, Long> {

    Optional<arbitrage> findById(Long id);
    Optional<arbitrage> findByName(String name);

}