package tn.stadna.project.services.gamificationServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.stadna.project.dto.AttemptRequestDTO;
import tn.stadna.project.dto.ChallengeAttemptDTO;
import tn.stadna.project.dto.SkillChallengeDTO;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.gamificationEntities.ChallengeAttempt;
import tn.stadna.project.entities.gamificationEntities.SkillChallenge;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.repository.gamificationRepository.ChallengeAttemptRepository;
import tn.stadna.project.repository.gamificationRepository.SkillChallengeRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SkillChallengeServiceImpl implements SkillChallengeService {

    private final SkillChallengeRepository challengeRepo;
    private final ChallengeAttemptRepository attemptRepo;
    private final UserRepository userRepository;

    @Autowired
    public SkillChallengeServiceImpl(SkillChallengeRepository challengeRepo,
                                     ChallengeAttemptRepository attemptRepo,
                                     UserRepository userRepository) {
        this.challengeRepo = challengeRepo;
        this.attemptRepo = attemptRepo;
        this.userRepository = userRepository;
    }

    @Override
    public List<SkillChallengeDTO> getAllChallenges() {
        return challengeRepo.findAll().stream().map(this::toDTO).toList();
    }

    @Override
    public SkillChallengeDTO getChallengeById(Long id) {
        return toDTO(challengeRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Challenge not found: " + id)));
    }

    @Override
    public SkillChallengeDTO createChallenge(SkillChallengeDTO dto) {
        SkillChallenge ch = SkillChallenge.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .maxScore(dto.getMaxScore())
                .gameType(dto.getGameType() != null ? dto.getGameType() : "PENALTY_SHOOTING")
                .build();
        return toDTO(challengeRepo.save(ch));
    }

    @Override
    public SkillChallengeDTO updateChallenge(Long id, SkillChallengeDTO dto) {
        SkillChallenge ch = challengeRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Challenge not found: " + id));
        ch.setName(dto.getName());
        ch.setDescription(dto.getDescription());
        ch.setMaxScore(dto.getMaxScore());
        if (dto.getGameType() != null) ch.setGameType(dto.getGameType());
        return toDTO(challengeRepo.save(ch));
    }

    @Override
    public void deleteChallenge(Long id) {
        SkillChallenge ch = challengeRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Challenge not found: " + id));
        challengeRepo.delete(ch);
    }

    @Override
    public ChallengeAttemptDTO saveAttempt(Long challengeId, AttemptRequestDTO request) {
        SkillChallenge challenge = challengeRepo.findById(challengeId)
                .orElseThrow(() -> new IllegalArgumentException("Challenge not found"));

        if (request.getScore() > challenge.getMaxScore()) {
            throw new IllegalArgumentException("Score exceeds maximum allowed");
        }

        ChallengeAttempt attempt = ChallengeAttempt.builder()
                .challengeId(challengeId)
                .userId(request.getUserId())
                .score(request.getScore())
                .attemptTime(LocalDateTime.now())
                .build();

        return toAttemptDTO(attemptRepo.save(attempt));
    }

    @Override
    public List<ChallengeAttemptDTO> getTopScores(Long challengeId) {
        return attemptRepo.findTop10ByChallengeIdOrderByScoreDesc(challengeId)
                .stream().map(this::toAttemptDTO).toList();
    }

    @Override
    public List<ChallengeAttemptDTO> getUserAttempts(Long challengeId, Long userId) {
        return attemptRepo.findByChallengeIdAndUserIdOrderByAttemptTimeDesc(challengeId, userId)
                .stream().map(this::toAttemptDTO).toList();
    }

    private SkillChallengeDTO toDTO(SkillChallenge ch) {
        return SkillChallengeDTO.builder()
                .id(ch.getId())
                .name(ch.getName())
                .description(ch.getDescription())
                .maxScore(ch.getMaxScore())
                .gameType(ch.getGameType())
                .build();
    }

    private ChallengeAttemptDTO toAttemptDTO(ChallengeAttempt attempt) {
        String username = userRepository.findById(attempt.getUserId())
                .map(User::getUsername).orElse("Unknown");
        return ChallengeAttemptDTO.builder()
                .id(attempt.getId())
                .challengeId(attempt.getChallengeId())
                .userId(attempt.getUserId())
                .username(username)
                .score(attempt.getScore())
                .attemptTime(attempt.getAttemptTime())
                .build();
    }
}
