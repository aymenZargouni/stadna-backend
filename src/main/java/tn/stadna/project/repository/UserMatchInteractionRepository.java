package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.UserMatchInteraction;
import java.util.List;

@Repository
public interface UserMatchInteractionRepository extends JpaRepository<UserMatchInteraction, Long> {
    List<UserMatchInteraction> findByUserId(Long userId);
    List<UserMatchInteraction> findByMatchId(Long matchId);
}
