package tn.stadna.project.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.stadna.project.dto.FantasyTeamDTO;
import tn.stadna.project.entities.FantasyGame;
import tn.stadna.project.entities.FantasyGame.FantasyGameStatus;
import tn.stadna.project.entities.FantasyTeam;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.FantasyGameRepository;
import tn.stadna.project.repository.FantasyTeamRepository;
import tn.stadna.project.repository.UserRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FantasyTeamServiceImpl implements FantasyTeamService {

    private final FantasyTeamRepository fantasyTeamRepository;
    private final FantasyGameRepository fantasyGameRepository;
    private final UserRepository userRepository;

    @Override
    public FantasyTeamDTO joinGame(Long fantasyGameId, Long userId) {
        // Check fantasy game exists
        FantasyGame fantasyGame = fantasyGameRepository.findById(fantasyGameId)
                .orElseThrow(() -> new RuntimeException("Fantasy game not found with id: " + fantasyGameId));

        // Game must be UPCOMING to join
        if (fantasyGame.getStatus() != FantasyGameStatus.UPCOMING) {
            throw new RuntimeException("You can only join a fantasy game that is UPCOMING.");
        }

        // Check user exists
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        // A user can only join once per game
        if (fantasyTeamRepository.existsByFantasyGameIdAndUserId(fantasyGameId, userId)) {
            throw new RuntimeException("User has already joined this fantasy game.");
        }

        FantasyTeam fantasyTeam = FantasyTeam.builder()
                .fantasyGame(fantasyGame)
                .user(user)
                .remainingBudget(fantasyGame.getBudget()) // starts with full budget
                .totalPoints(0)                           // starts with 0 points
                .build();

        return toDTO(fantasyTeamRepository.save(fantasyTeam));
    }

    @Override
    public FantasyTeamDTO getFantasyTeamById(Long id) {
        FantasyTeam fantasyTeam = fantasyTeamRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy team not found with id: " + id));
        return toDTO(fantasyTeam);
    }

    @Override
    public List<FantasyTeamDTO> getAllFantasyTeams() {
        return fantasyTeamRepository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public FantasyTeamDTO updateFantasyTeam(Long id, FantasyTeamDTO dto) {
        FantasyTeam fantasyTeam = fantasyTeamRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy team not found with id: " + id));

        // Only budget and points can be updated (done automatically by transfer/points logic)
        fantasyTeam.setRemainingBudget(dto.getRemainingBudget());
        fantasyTeam.setTotalPoints(dto.getTotalPoints());

        return toDTO(fantasyTeamRepository.save(fantasyTeam));
    }

    @Override
    public void leaveGame(Long id) {
        FantasyTeam fantasyTeam = fantasyTeamRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy team not found with id: " + id));

        // Can only leave if game is still UPCOMING
        if (fantasyTeam.getFantasyGame().getStatus() != FantasyGameStatus.UPCOMING) {
            throw new RuntimeException("Cannot leave a fantasy game that is already ACTIVE or FINISHED.");
        }

        fantasyTeamRepository.delete(fantasyTeam);
    }

    private FantasyTeamDTO toDTO(FantasyTeam fantasyTeam) {
        return FantasyTeamDTO.builder()
                .id(fantasyTeam.getId())
                .fantasyGameId(fantasyTeam.getFantasyGame().getId())
                .userId(fantasyTeam.getUser().getId())
                .username(fantasyTeam.getUser().getUsername())
                .remainingBudget(fantasyTeam.getRemainingBudget())
                .totalPoints(fantasyTeam.getTotalPoints())
                .build();
    }
}