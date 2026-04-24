package tn.stadna.project.services.gamificationServices;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.stadna.project.dto.FantasyTeamDTO;
import tn.stadna.project.entities.gamificationEntities.FantasyGame;
import tn.stadna.project.entities.gamificationEntities.FantasyGame.FantasyGameStatus;
import tn.stadna.project.entities.gamificationEntities.FantasyTeam;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.repository.gamificationRepository.FantasyGameRepository;
import tn.stadna.project.repository.gamificationRepository.FantasyTeamRepository;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FantasyTeamServiceImpl implements FantasyTeamService {

    private final FantasyTeamRepository fantasyTeamRepository;
    private final FantasyGameRepository fantasyGameRepository;
    private final UserRepository userRepository;

    @Override
    public FantasyTeamDTO joinGame(Long fantasyGameId, Long userId, String teamName) {
        // Check fantasy game exists
        FantasyGame fantasyGame = fantasyGameRepository.findById(fantasyGameId)
                .orElseThrow(() -> new RuntimeException("Fantasy game not found with id: " + fantasyGameId));

        // Game must be ACTIVE to join
        if (fantasyGame.getStatus() != FantasyGameStatus.ACTIVE) {
            throw new RuntimeException("You can only join a fantasy game that is ACTIVE.");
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
                .teamName(teamName)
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

        fantasyTeam.setTeamName(dto.getTeamName());
        fantasyTeam.setRemainingBudget(dto.getRemainingBudget());
        fantasyTeam.setTotalPoints(dto.getTotalPoints());
        if (dto.getSquadJson() != null) {
            fantasyTeam.setSquadJson(dto.getSquadJson());
        }

        return toDTO(fantasyTeamRepository.save(fantasyTeam));
    }

    @Override
    public List<FantasyTeamDTO> getLeaderboard(Long fantasyGameId) {
        return fantasyTeamRepository.findByFantasyGameId(fantasyGameId)
                .stream()
                .sorted((a, b) -> b.getTotalPoints() - a.getTotalPoints())
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public void leaveGame(Long id) {
        FantasyTeam fantasyTeam = fantasyTeamRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy team not found with id: " + id));

        // Can only leave if game is still ACTIVE
        if (fantasyTeam.getFantasyGame().getStatus() != FantasyGameStatus.ACTIVE) {
            throw new RuntimeException("Cannot leave a fantasy game that is not ACTIVE.");
        }

        fantasyTeamRepository.delete(fantasyTeam);
    }

    private FantasyTeamDTO toDTO(FantasyTeam fantasyTeam) {
        return FantasyTeamDTO.builder()
                .id(fantasyTeam.getId())
                .fantasyGameId(fantasyTeam.getFantasyGame().getId())
                .userId(fantasyTeam.getUser().getId())
                .username(fantasyTeam.getUser().getUsername())
                .teamName(fantasyTeam.getTeamName())
                .remainingBudget(fantasyTeam.getRemainingBudget())
                .totalPoints(fantasyTeam.getTotalPoints())
                .squadJson(fantasyTeam.getSquadJson())
                .build();
    }
}