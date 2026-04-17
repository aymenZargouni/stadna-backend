package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.MatchLocation;
import java.util.Optional;

@Repository
public interface MatchLocationRepository extends JpaRepository<MatchLocation, Long> {
    Optional<MatchLocation> findByMatchId(Long matchId);
}
