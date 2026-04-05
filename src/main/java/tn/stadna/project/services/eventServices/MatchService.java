package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.repository.TournamentRepository;
import tn.stadna.project.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final TournamentRepository tournamentRepository;
    private final UserRepository userRepository;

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

    public Match create(Match match) {
        return matchRepository.save(match);
    }

    public Match create(Match match, Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new RuntimeException("Tournament not found with id: " + tournamentId));
        match.setTournament(tournament);
        return matchRepository.save(match);
    }

    public Match joinMatch(Long matchId, Long userId) {
        System.out.println("MatchService.joinMatch called with matchId: " + matchId + ", userId: " + userId);
        
        Match match = getById(matchId);
        System.out.println("Found match: " + match.getId());
        
        // Get the user by ID from the request
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        
        System.out.println("Found user: " + user.getId() + " - " + user.getUsername());
        
        match.setUser(user);
        Match savedMatch = matchRepository.save(match);
        
        System.out.println("Saved match with user ID: " + (savedMatch.getUser() != null ? savedMatch.getUser().getId() : "null"));
        
        return savedMatch;
    }

    public Match leaveMatch(Long matchId) {
        Match match = getById(matchId);
        match.setUser(null);
        return matchRepository.save(match);
    }

    public Match update(Long id, Match updated) {
        Match existing = getById(id);
        existing.setHomeTeamId(updated.getHomeTeamId());
        existing.setAwayTeamId(updated.getAwayTeamId());
        existing.setMatchDate(updated.getMatchDate());
        existing.setHomeScore(updated.getHomeScore());
        existing.setAwayScore(updated.getAwayScore());
        existing.setStatus(updated.getStatus());
        return matchRepository.save(existing);
    }

    public void delete(Long id) {
        matchRepository.deleteById(id);
    }
}
