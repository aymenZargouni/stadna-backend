package tn.stadna.project.repository.gamificationRepository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.gamificationEntities.ChallengeAttempt;

import java.util.List;

public interface ChallengeAttemptRepository extends JpaRepository<ChallengeAttempt, Long> {
    List<ChallengeAttempt> findTop10ByChallengeIdOrderByScoreDesc(Long challengeId);
    List<ChallengeAttempt> findByChallengeIdAndUserIdOrderByAttemptTimeDesc(Long challengeId, Long userId);
}

