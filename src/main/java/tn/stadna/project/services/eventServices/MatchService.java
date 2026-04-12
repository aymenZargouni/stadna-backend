package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.MatchParticipant;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.MatchParticipantRepository;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.repository.TournamentRepository;
import tn.stadna.project.repository.UserRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final TournamentRepository tournamentRepository;
    private final UserRepository userRepository;
    private final MatchParticipantRepository matchParticipantRepository;

    public List<Match> getAll() {
        return matchRepository.findAll();
    }

    public Match getById(Long id) {
        return matchRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Match not found with id: " + id));
    }

    public List<Match> getByTournament(Long tournamentId) {
        return matchRepository.findByTournamentId(tournamentId);
    }

    // Filter matches by status
    public List<Match> filterByStatus(Match.MatchStatus status) {
        return matchRepository.findByStatus(status);
    }

    // Filter matches by date range
    public List<Match> filterByDateRange(java.time.LocalDateTime startDate, java.time.LocalDateTime endDate) {
        return matchRepository.findByDateRange(startDate, endDate);
    }

    // Search matches by team name (home or away)
    public List<Match> searchByTeamName(String teamName) {
        return matchRepository.searchByTeamName(teamName);
    }

    // Search by team name and status
    public List<Match> searchByTeamNameAndStatus(String teamName, Match.MatchStatus status) {
        return matchRepository.searchByTeamNameAndStatus(teamName, status);
    }

    // Filter matches with available spots
    public List<Match> getMatchesWithAvailableSpots() {
        return matchRepository.findMatchesWithAvailableSpots();
    }

    // Filter full matches (both teams full)
    public List<Match> getMatchesFull() {
        return matchRepository.findMatchesFull();
    }

    // Combined filter with all parameters
    public List<Match> findWithFilters(String teamName, Match.MatchStatus status, Long tournamentId,
                                        java.time.LocalDateTime startDate, java.time.LocalDateTime endDate) {
        return matchRepository.findWithFilters(teamName, status, tournamentId, startDate, endDate);
    }

    public Match create(Match match) {
        return matchRepository.save(match);
    }

    public Match create(Match match, Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new RuntimeException("Tournament not found with id: " + tournamentId));
        match.setTournament(tournament);
        return matchRepository.save(match);
    }

    @Transactional
    public Match joinMatch(Long matchId, Long userId, Long teamId) {
        System.out.println("MatchService.joinMatch called with matchId: " + matchId + ", userId: " + userId + ", teamId: " + teamId);
        
        Match match = getById(matchId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        
        // Check if match is scheduled (can only join scheduled matches)
        if (match.getStatus() != Match.MatchStatus.SCHEDULED) {
            throw new RuntimeException("Cannot join match that is not scheduled. Current status: " + match.getStatus());
        }
        
        // Validate team selection
        if (teamId == null) {
            throw new RuntimeException("Team ID is required to join a match");
        }
        
        if (!teamId.equals(match.getHomeTeamId()) && !teamId.equals(match.getAwayTeamId())) {
            throw new RuntimeException("Invalid team selection. Must join either home team or away team");
        }
        
        // Check if user has already joined this match using the new table
        if (matchParticipantRepository.existsByMatchIdAndUserId(matchId, userId)) {
            throw new RuntimeException("User has already joined this match");
        }
        
        // Check spots availability based on team selection
        boolean joiningHomeTeam = teamId.equals(match.getHomeTeamId());
        
        if (joiningHomeTeam) {
            if (match.isHomeTeamFull()) {
                throw new RuntimeException("Home team is full. No spots available.");
            }
            match.incrementHomeTeamParticipants();
        } else {
            if (match.isAwayTeamFull()) {
                throw new RuntimeException("Away team is full. No spots available.");
            }
            match.incrementAwayTeamParticipants();
        }
        
        // Create participant record in the new table
        MatchParticipant participant = new MatchParticipant();
        participant.setMatch(match);
        participant.setUser(user);
        participant.setTeamId(teamId);
        matchParticipantRepository.save(participant);
        
        Match savedMatch = matchRepository.save(match);
        System.out.println("User " + userId + " joined match " + matchId + " on team " + teamId);
        
        return savedMatch;
    }

    @Transactional
    public Match leaveMatch(Long matchId, Long userId) {
        System.out.println("MatchService.leaveMatch called with matchId: " + matchId + ", userId: " + userId);
        
        Match match = getById(matchId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        
        // Find the participant record
        MatchParticipant participant = matchParticipantRepository
                .findByMatchIdAndUserId(matchId, userId)
                .orElseThrow(() -> new RuntimeException("User has not joined this match"));
        
        Long teamId = participant.getTeamId();
        System.out.println("User joined teamId: " + teamId);
        
        // Decrement participant count for that team
        if (teamId.equals(match.getHomeTeamId())) {
            System.out.println("Decrementing home team participants");
            match.decrementHomeTeamParticipants();
        } else if (teamId.equals(match.getAwayTeamId())) {
            System.out.println("Decrementing away team participants");
            match.decrementAwayTeamParticipants();
        }
        
        // Delete the participant record
        matchParticipantRepository.delete(participant);
        
        Match savedMatch = matchRepository.save(match);
        System.out.println("User " + userId + " successfully left match " + matchId);
        
        return savedMatch;
    }

    // Get user's joined matches using the new table
    public List<Map<String, Object>> getUserJoinedMatches(Long userId) {
        List<MatchParticipant> participants = matchParticipantRepository.findByUserId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (MatchParticipant participant : participants) {
            Map<String, Object> entry = new HashMap<>();
            entry.put("matchId", participant.getMatch().getId());
            entry.put("teamId", participant.getTeamId());
            result.add(entry);
        }
        
        return result;
    }

    public Match update(Long id, Match updated) {
        Match existing = getById(id);
        existing.setHomeTeamId(updated.getHomeTeamId());
        existing.setAwayTeamId(updated.getAwayTeamId());
        existing.setMatchDate(updated.getMatchDate());
        existing.setHomeScore(updated.getHomeScore());
        existing.setAwayScore(updated.getAwayScore());
        existing.setStatus(updated.getStatus());
        
        // Update player spot tracking fields if provided
        if (updated.getMaxPlayersPerTeam() != null) {
            existing.setMaxPlayersPerTeam(updated.getMaxPlayersPerTeam());
        }
        if (updated.getHomeTeamParticipants() != null) {
            existing.setHomeTeamParticipants(updated.getHomeTeamParticipants());
        }
        if (updated.getAwayTeamParticipants() != null) {
            existing.setAwayTeamParticipants(updated.getAwayTeamParticipants());
        }
        
        return matchRepository.save(existing);
    }

    public void delete(Long id) {
        matchRepository.deleteById(id);
    }
}
