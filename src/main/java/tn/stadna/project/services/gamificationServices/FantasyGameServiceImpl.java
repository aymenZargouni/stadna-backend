package tn.stadna.project.services.gamificationServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.stadna.project.dto.FantasyGameDTO;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.gamificationEntities.FantasyGame;
import tn.stadna.project.entities.gamificationEntities.FantasyGame.FantasyGameStatus;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.repository.TournamentRepository;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.repository.gamificationRepository.FantasyGameRepository;
import tn.stadna.project.repository.gamificationRepository.FantasyTeamRepository;
import tn.stadna.project.services.EmailService;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FantasyGameServiceImpl implements FantasyGameService {

    private final FantasyGameRepository fantasyGameRepository;
    private final TournamentRepository tournamentRepository;
    private final FantasyTeamRepository fantasyTeamRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    @Override
    public FantasyGameDTO createFantasyGame(FantasyGameDTO dto) {
        if (fantasyGameRepository.existsByTournamentId(dto.getTournamentId())) {
            throw new RuntimeException("A fantasy game already exists for this tournament.");
        }

        Tournament tournament = tournamentRepository.findById(dto.getTournamentId())
                .orElseThrow(() -> new RuntimeException("Tournament not found with id: " + dto.getTournamentId()));

        FantasyGame fantasyGame = FantasyGame.builder()
                .tournament(tournament)
                .fantasyGameName(dto.getFantasyGameName())
                .budget(dto.getBudget())
                .status(FantasyGameStatus.UPCOMING)
                .publishDate(dto.getPublishDate())
                .finishDate(dto.getFinishDate())
                .build();

        return toDTO(fantasyGameRepository.save(fantasyGame));
    }

    @Override
    public FantasyGameDTO getFantasyGameById(Long id) {
        FantasyGame fantasyGame = fantasyGameRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy game not found with id: " + id));
        return toDTO(fantasyGame);
    }

    @Override
    public List<FantasyGameDTO> getAllFantasyGames() {
        return fantasyGameRepository.findAll()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public FantasyGameDTO updateFantasyGame(Long id, FantasyGameDTO dto) {
        FantasyGame fantasyGame = fantasyGameRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy game not found with id: " + id));

        fantasyGame.setFantasyGameName(dto.getFantasyGameName());
        fantasyGame.setBudget(dto.getBudget());
        fantasyGame.setPublishDate(dto.getPublishDate());
        fantasyGame.setFinishDate(dto.getFinishDate());
        if (dto.getStatus() != null) {
            fantasyGame.setStatus(dto.getStatus());
        }

        return toDTO(fantasyGameRepository.save(fantasyGame));
    }

    @Override
    public void deleteFantasyGame(Long id) {
        FantasyGame fantasyGame = fantasyGameRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy game not found with id: " + id));

        fantasyTeamRepository.deleteAll(fantasyTeamRepository.findByFantasyGameId(id));
        fantasyGameRepository.delete(fantasyGame);
    }

    @Override
    public void notifyAllUsers(Long id) {
        FantasyGame game = fantasyGameRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy game not found with id: " + id));

        List<User> users = userRepository.findAll();
        for (User user : users) {
            emailService.sendFantasyGameActivationEmail(
                    user.getEmail(),
                    user.getUsername(),
                    game.getFantasyGameName(),
                    game.getTournament().getName(),
                    game.getBudget()
            );
        }
    }

    private FantasyGameDTO toDTO(FantasyGame fantasyGame) {
        return FantasyGameDTO.builder()
                .id(fantasyGame.getId())
                .tournamentId(fantasyGame.getTournament().getId())
                .tournamentName(fantasyGame.getTournament().getName())
                .fantasyGameName(fantasyGame.getFantasyGameName())
                .budget(fantasyGame.getBudget())
                .status(fantasyGame.getStatus())
                .publishDate(fantasyGame.getPublishDate())
                .finishDate(fantasyGame.getFinishDate())
                .build();
    }
}