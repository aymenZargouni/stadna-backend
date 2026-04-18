package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.repository.TournamentRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;

    public List<Tournament> getAll() {
        return tournamentRepository.findAll();
    }

    // Search tournaments by name
    public List<Tournament> searchByName(String searchTerm) {
        return tournamentRepository.searchByName(searchTerm);
    }

    // Filter by status
    public List<Tournament> filterByStatus(Tournament.TournamentStatus status) {
        return tournamentRepository.findByStatus(status);
    }

    // Filter by date range
    public List<Tournament> filterByDateRange(LocalDate startDate, LocalDate endDate) {
        return tournamentRepository.findByDateRange(startDate, endDate);
    }

    // Combined filter with all parameters
    public List<Tournament> findWithFilters(String searchTerm, Tournament.TournamentStatus status,
                                               LocalDate startDate, LocalDate endDate) {
        return tournamentRepository.findWithFilters(searchTerm, status, startDate, endDate);
    }

    public Tournament getById(Long id) {
        return tournamentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tournament not found with id: " + id));
    }

    public Tournament create(Tournament tournament) {
        if (tournament.getMatchIds() != null) {
            List<Match> matches = matchRepository.findAllById(tournament.getMatchIds());
            // Attach the loaded matches to this tournament (owning side is Match.tournament).
            matches.forEach(match -> match.setTournament(tournament));
            tournament.setMatches(matches);
        } else if (tournament.getMatches() != null) {
            tournament.getMatches().forEach(match -> match.setTournament(tournament));
        }
        return tournamentRepository.save(tournament);
    }

    public Tournament update(Long id, Tournament updated) {
        Tournament existing = getById(id);
        existing.setName(updated.getName());
        existing.setStartDate(updated.getStartDate());
        existing.setEndDate(updated.getEndDate());
        existing.setStatus(updated.getStatus());

        if (updated.getMatchIds() != null) {
            // Replace matches based on IDs, but mutate the existing collection to keep orphanRemoval happy
            List<Match> matches = matchRepository.findAllById(updated.getMatchIds());
            matches.forEach(match -> match.setTournament(existing));

            if (existing.getMatches() != null) {
                existing.getMatches().clear();
                existing.getMatches().addAll(matches);
            } else {
                existing.setMatches(matches);
            }
        } else if (updated.getMatches() != null) {
            // Update using full Match objects from the request
            updated.getMatches().forEach(match -> match.setTournament(existing));

            if (existing.getMatches() != null) {
                existing.getMatches().clear();
                existing.getMatches().addAll(updated.getMatches());
            } else {
                existing.setMatches(updated.getMatches());
            }
        }

        return tournamentRepository.save(existing);
    }

    public void delete(Long id) {
        tournamentRepository.deleteById(id);
    }
}
