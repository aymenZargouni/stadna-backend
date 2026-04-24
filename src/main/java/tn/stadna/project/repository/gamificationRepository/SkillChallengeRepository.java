package tn.stadna.project.repository.gamificationRepository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.gamificationEntities.SkillChallenge;

public interface SkillChallengeRepository extends JpaRepository<SkillChallenge, Long> {
}

