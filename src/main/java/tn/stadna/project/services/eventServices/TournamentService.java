package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.repository.TournamentRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TournamentService {

    private final TournamentRepository tournamentRepository;

    public List<Tournament> getAll() {
        return tournamentRepository.findAll();
    }

    public Tournament getById(Long id) {
        return tournamentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tournament not found with id: " + id));
    }

    public Tournament create(Tournament tournament) {
        return tournamentRepository.save(tournament);
    }

    public Tournament update(Long id, Tournament updated) {
        Tournament existing = getById(id);
        existing.setName(updated.getName());
        existing.setStartDate(updated.getStartDate());
        existing.setEndDate(updated.getEndDate());
        existing.setStatus(updated.getStatus());
        return tournamentRepository.save(existing);
    }

    public void delete(Long id) {
        tournamentRepository.deleteById(id);
    }
}
