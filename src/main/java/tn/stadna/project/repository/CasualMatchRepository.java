package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.CasualMatch;
import java.util.List;

public interface CasualMatchRepository extends JpaRepository<CasualMatch, Long> {
    List<CasualMatch> findByCreatorUserId(Long creatorUserId);
}
