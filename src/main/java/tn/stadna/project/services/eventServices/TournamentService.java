package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.entities.TournamentMatch;
import tn.stadna.project.dto.LeagueStandingDTO;
import tn.stadna.project.repository.TeamRepository;
import tn.stadna.project.repository.TournamentMatchRepository;
import tn.stadna.project.repository.TournamentRepository;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final TournamentMatchRepository tournamentMatchRepository;
    private final TeamRepository teamRepository;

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
            List<TournamentMatch> matches = tournamentMatchRepository.findAllById(tournament.getMatchIds());
            // Attach the loaded matches to this tournament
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
            // Replace matches based on IDs
            List<TournamentMatch> matches = tournamentMatchRepository.findAllById(updated.getMatchIds());
            matches.forEach(match -> match.setTournament(existing));

            if (existing.getMatches() != null) {
                existing.getMatches().clear();
                existing.getMatches().addAll(matches);
            } else {
                existing.setMatches(matches);
            }
        } else if (updated.getMatches() != null) {
            // Update using full TournamentMatch objects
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

    public List<LeagueStandingDTO> getLeagueStandings(Long tournamentId) {
        List<TournamentMatch> matches = tournamentMatchRepository.findByTournamentIdAndStatus(tournamentId, Match.MatchStatus.PLAYED);
        Map<Long, LeagueStandingDTO> standingsMap = new HashMap<>();

        for (TournamentMatch match : matches) {
            updateStandingForTeam(standingsMap, match.getHomeTeamId(), match.getHomeScore(), match.getAwayScore());
            updateStandingForTeam(standingsMap, match.getAwayTeamId(), match.getAwayScore(), match.getHomeScore());
        }

        // Add team names
        standingsMap.values().forEach(standing -> {
            standing.setTeamName(teamRepository.findById(standing.getTeamId())
                    .map(tn.stadna.project.entities.Team::getName)
                    .orElse("Unknown Team"));
        });

        return standingsMap.values().stream()
                .sorted(Comparator.comparing(LeagueStandingDTO::getPoints).reversed()
                        .thenComparing(LeagueStandingDTO::getGoalDifference).reversed()
                        .thenComparing(LeagueStandingDTO::getGoalsFor).reversed())
                .collect(Collectors.toList());
    }

    private void updateStandingForTeam(Map<Long, LeagueStandingDTO> standingsMap, Long teamId, Integer goalsFor, Integer goalsAgainst) {
        LeagueStandingDTO standing = standingsMap.computeIfAbsent(teamId, id -> LeagueStandingDTO.builder()
                .teamId(id)
                .played(0).won(0).drawn(0).lost(0)
                .goalsFor(0).goalsAgainst(0).goalDifference(0).points(0)
                .build());

        standing.setPlayed(standing.getPlayed() + 1);
        standing.setGoalsFor(standing.getGoalsFor() + goalsFor);
        standing.setGoalsAgainst(standing.getGoalsAgainst() + goalsAgainst);
        standing.setGoalDifference(standing.getGoalsFor() - standing.getGoalsAgainst());

        if (goalsFor > goalsAgainst) {
            standing.setWon(standing.getWon() + 1);
            standing.setPoints(standing.getPoints() + 3);
        } else if (goalsFor < goalsAgainst) {
            standing.setLost(standing.getLost() + 1);
        } else {
            standing.setDrawn(standing.getDrawn() + 1);
            standing.setPoints(standing.getPoints() + 1);
        }
    }
}

