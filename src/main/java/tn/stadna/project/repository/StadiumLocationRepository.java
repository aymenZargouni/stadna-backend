package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.StadiumLocation;
import java.util.Optional;

@Repository
public interface StadiumLocationRepository extends JpaRepository<StadiumLocation, Long> {
    Optional<StadiumLocation> findByStadiumId(Long stadiumId);
}
