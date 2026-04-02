package tn.stadna.project.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.stadna.project.dto.FantasyGameDTO;
import tn.stadna.project.entities.FantasyGame;
import tn.stadna.project.entities.FantasyGame.FantasyGameStatus;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.repository.FantasyGameRepository;
import tn.stadna.project.repository.TournamentRepository;
import tn.stadna.project.services.FantasyGameService;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FantasyGameServiceImpl implements FantasyGameService {

    private final FantasyGameRepository fantasyGameRepository;
    private final TournamentRepository tournamentRepository;

    @Override
    public FantasyGameDTO createFantasyGame(FantasyGameDTO dto) {
        if (fantasyGameRepository.existsByTournamentId(dto.getTournamentId())) {
            throw new RuntimeException("A fantasy game already exists for this tournament.");
        }

        Tournament tournament = tournamentRepository.findById(dto.getTournamentId())
                .orElseThrow(() -> new RuntimeException("Tournament not found with id: " + dto.getTournamentId()));

        FantasyGame fantasyGame = FantasyGame.builder()
                .tournament(tournament)
                .budget(dto.getBudget())
                .status(FantasyGameStatus.UPCOMING)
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

        if (fantasyGame.getStatus() == FantasyGameStatus.ACTIVE ||
                fantasyGame.getStatus() == FantasyGameStatus.FINISHED) {
            throw new RuntimeException("Cannot update a fantasy game that is already ACTIVE or FINISHED.");
        }

        fantasyGame.setBudget(dto.getBudget());
        fantasyGame.setStatus(dto.getStatus());

        return toDTO(fantasyGameRepository.save(fantasyGame));
    }

    @Override
    public void deleteFantasyGame(Long id) {
        FantasyGame fantasyGame = fantasyGameRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Fantasy game not found with id: " + id));

        if (fantasyGame.getStatus() != FantasyGameStatus.UPCOMING) {
            throw new RuntimeException("Cannot delete a fantasy game that is already ACTIVE or FINISHED.");
        }

        fantasyGameRepository.delete(fantasyGame);
    }

    private FantasyGameDTO toDTO(FantasyGame fantasyGame) {
        return FantasyGameDTO.builder()
                .id(fantasyGame.getId())
                .tournamentId(fantasyGame.getTournament().getId())
                .tournamentName(fantasyGame.getTournament().getName())
                .budget(fantasyGame.getBudget())
                .status(fantasyGame.getStatus())
                .build();
    }
}