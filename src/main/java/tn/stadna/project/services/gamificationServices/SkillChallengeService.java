package tn.stadna.project.services.gamificationServices;

import tn.stadna.project.dto.AttemptRequestDTO;
import tn.stadna.project.dto.ChallengeAttemptDTO;
import tn.stadna.project.dto.SkillChallengeDTO;

import java.util.List;

public interface SkillChallengeService {
    List<SkillChallengeDTO> getAllChallenges();
    SkillChallengeDTO getChallengeById(Long id);
    SkillChallengeDTO createChallenge(SkillChallengeDTO dto);
    SkillChallengeDTO updateChallenge(Long id, SkillChallengeDTO dto);
    void deleteChallenge(Long id);
    ChallengeAttemptDTO saveAttempt(Long challengeId, AttemptRequestDTO request);
    List<ChallengeAttemptDTO> getTopScores(Long challengeId);
    List<ChallengeAttemptDTO> getUserAttempts(Long challengeId, Long userId);
}


