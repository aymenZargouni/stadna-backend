package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.Stadium;
import java.util.List;
import java.util.Optional;

public interface StadiumRepository extends JpaRepository<Stadium, Long> {

    List<Stadium> findByIsActiveTrue();
    
    Optional<Stadium> findByIdAndIsActiveTrue(Long id);
    
    List<Stadium> findByLocationContainingIgnoreCase(String location);
    
    List<Stadium> findByNameContainingIgnoreCase(String name);
    
    Optional<Stadium> findByIdAndIsActiveFalse(Long id);
    
    List<Stadium> findByIsActiveFalse();
}
