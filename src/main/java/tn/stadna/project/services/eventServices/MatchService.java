package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.*;
import tn.stadna.project.repository.*;
import tn.stadna.project.services.MatchProbabilityClient;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final TournamentMatchRepository tournamentMatchRepository;
    private final CasualMatchRepository casualMatchRepository;
    private final TournamentRepository tournamentRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final MatchParticipantRepository matchParticipantRepository;
    private final MatchLocationRepository matchLocationRepository;
    private final UserMatchInteractionRepository userMatchInteractionRepository;
    private final MatchProbabilityClient probabilityClient;
    private final StadiumRepository stadiumRepository;

    public List<Match> getAll() {
        return tournamentMatchRepository.findAll().stream()
                .map(m -> {
                    Match match = (Match) m;
                    enrichTeamNames(match);
                    return match;
                })
                .collect(Collectors.toList());
    }

    public Match getById(Long id) {
        Match match = matchRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Match not found with id: " + id));
        enrichTeamNames(match);
        return match;
    }

    public List<Match> getByTournament(Long tournamentId) {
        return tournamentMatchRepository.findByTournamentId(tournamentId).stream()
                .map(m -> (Match) m)
                .collect(Collectors.toList());
    }

    public List<Match> getCasualMatches() {
        List<CasualMatch> casualMatches = casualMatchRepository.findAll();
        // Process ML Weather & Traffic Probabilities
        for (CasualMatch match : casualMatches) {
            // Enrich team names
            enrichTeamNames(match);

            // Enrich with location for Map
            MatchLocation loc = matchLocationRepository.findByMatchId(match.getId()).orElse(null);
            if (loc != null && loc.getLatitude() != null && loc.getLongitude() != null) {
                match.setLatitude(loc.getLatitude().doubleValue());
                match.setLongitude(loc.getLongitude().doubleValue());
            }

            // Enrich with probabilities for UI
            try {
                MatchProbabilityClient.MLProbabilityResponse response = probabilityClient.getProbability(match);
                match.setOccurrenceProbability(response.getProbability());
                match.setSafetyWarning(response.getVerdict());
            } catch (Exception e) {
                match.setOccurrenceProbability(0.99); // Safe fallback
                match.setSafetyWarning("SAFE");
            }
        }
        return casualMatches.stream()
                .filter(m -> m.getStatus() == Match.MatchStatus.SCHEDULED)
                .map(m -> (Match) m)
                .collect(Collectors.toList());
    }

    @Transactional
    public Match createCasualMatch(Match genericData, Long creatorUserId, String teamName, String address, Double lat, Double lon, Long stadiumId) {
        // --- STADIUM COORDINATE RECOVERY ---
        if (stadiumId != null && (lat == null || lon == null)) {
            System.out.println("[MatchService] Recovering coordinates for stadium ID: " + stadiumId);
            Stadium stadium = stadiumRepository.findById(stadiumId).orElse(null);
            if (stadium != null && stadium.getStadiumLocation() != null) {
                lat = stadium.getStadiumLocation().getLatitude();
                lon = stadium.getStadiumLocation().getLongitude();
                if (address == null || address.trim().isEmpty()) {
                    address = stadium.getName() + " (" + stadium.getLocation() + ")";
                }
                System.out.println("[MatchService] Recovered: " + lat + ", " + lon);
            }
        }

        CasualMatch match = new CasualMatch();
        match.setMatchDate(genericData.getMatchDate());
        match.setStatus(Match.MatchStatus.SCHEDULED);
        match.setMatchSource(Match.MatchSource.USER);
        
        if (genericData instanceof CasualMatch) {
            CasualMatch cm = (CasualMatch) genericData;
            match.setSkillLevel(cm.getSkillLevel());
            match.setIsPrivate(cm.getIsPrivate());
            match.setMatchCode(cm.getMatchCode());
            match.setDescription(cm.getDescription());
        }

        // --- TIME VALIDATION ---
        if (match.getMatchDate() != null && match.getMatchDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("PAST_DATE: Cannot create a match in the past.");
        }

        User user = userRepository.findById(creatorUserId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Team newTeam = new Team();
        newTeam.setName(teamName);
        newTeam.setCaptainId(creatorUserId);
        teamRepository.save(newTeam);

        match.setCreatorUserId(creatorUserId);
        match.setHomeTeamId(newTeam.getId()); // Explicitly set home team
        CasualMatch savedMatch = casualMatchRepository.save(match);
        
        System.out.println("[MatchService] Created Match ID: " + savedMatch.getId() + " with Home Team ID: " + newTeam.getId());

        // Save Location
        MatchLocation location = new MatchLocation();
        location.setMatch(savedMatch);
        location.setAddress(address);
        if (lat != null) location.setLatitude(java.math.BigDecimal.valueOf(lat));
        if (lon != null) location.setLongitude(java.math.BigDecimal.valueOf(lon));
        location.setMaxDistanceKm(50); // Default to 50km
        matchLocationRepository.save(location);

        MatchParticipant participant = new MatchParticipant();
        participant.setMatch(savedMatch);
        participant.setUser(user);
        participant.setTeamId(newTeam.getId());
        matchParticipantRepository.save(participant);

        savedMatch.incrementHomeTeamParticipants();
        Match finalMatch = matchRepository.save(savedMatch);
        enrichTeamNames(finalMatch);
        return finalMatch;
    }

    @Transactional
    public Match joinCasualMatch(Long matchId, Long userId, String side, String matchCode, String teamName) {
        CasualMatch match = casualMatchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Casual Match not found"));

        // Validate it's scheduled
        if (match.getStatus() != Match.MatchStatus.SCHEDULED) {
            throw new RuntimeException("Cannot join match that is not scheduled");
        }

        // Check if user has already joined
        if (matchParticipantRepository.existsByMatchIdAndUserId(matchId, userId)) {
            throw new RuntimeException("ALREADY_PARTICIPATING: User has already joined this match");
        }

        // Validate match code for private matches
        if (match.getIsPrivate()) {
            if (matchCode == null || !matchCode.equals(match.getMatchCode())) {
                throw new RuntimeException("Invalid match code.");
            }
        }

        User user = userRepository.findById(userId).orElseThrow();

        boolean joiningHome = "home".equalsIgnoreCase(side);
        Long teamId;

        if (joiningHome) {
            teamId = match.getHomeTeamId();
            if (teamId == null) {
                // Failsafe, creator should have made it
                teamId = 1L; 
            }
            if (match.getHomeTeamSpotsAvailable() <= 0) throw new RuntimeException("Home team full");
            match.incrementHomeTeamParticipants();
        } else {
            teamId = match.getAwayTeamId();
            if (teamId == null) {
                if (teamName != null && !teamName.trim().isEmpty()) {
                    Team newTeam = new Team();
                    newTeam.setName(teamName);
                    newTeam.setCaptainId(userId);
                    teamRepository.save(newTeam);
                    teamId = newTeam.getId();
                    System.out.println("[MatchService] Created Away Team ID: " + teamId + " with name: " + teamName);
                } else {
                    teamId = 2L; // Legacy fallback
                }
                match.setAwayTeamId(teamId);
                System.out.println("[MatchService] Set Away Team ID: " + teamId + " for Match ID: " + match.getId());
            }
            if (match.getAwayTeamSpotsAvailable() <= 0) throw new RuntimeException("Away team full");
            match.incrementAwayTeamParticipants();
        }

        MatchParticipant participant = new MatchParticipant();
        participant.setMatch(match);
        participant.setUser(user);
        participant.setTeamId(teamId);
        matchParticipantRepository.save(participant);

        Match updatedMatch = matchRepository.save(match);
        enrichTeamNames(updatedMatch);
        return updatedMatch;
    }

    public Match create(Match genericMatch) {
        TournamentMatch tm;
        if (genericMatch instanceof TournamentMatch) {
            tm = (TournamentMatch) genericMatch;
        } else {
            // Simplified conversion for backoffice form
            tm = new TournamentMatch();
            tm.setMatchDate(genericMatch.getMatchDate());
            tm.setStatus(Match.MatchStatus.SCHEDULED);
        }
        tm.setMatchSource(Match.MatchSource.ADMIN);
        return tournamentMatchRepository.save(tm);
    }

    public Match create(Match genericMatch, Long tournamentId) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new RuntimeException("Tournament not found"));
        
        TournamentMatch tm;
        if (genericMatch instanceof TournamentMatch) {
            tm = (TournamentMatch) genericMatch;
        } else {
            tm = new TournamentMatch();
            tm.setMatchDate(genericMatch.getMatchDate());
            tm.setStatus(Match.MatchStatus.SCHEDULED);
        }
        
        tm.setTournament(tournament);
        tm.setMatchSource(Match.MatchSource.ADMIN);
        return tournamentMatchRepository.save(tm);
    }

    @Transactional
    public Match joinMatch(Long matchId, Long userId, Long teamId) {
        Match match = getById(matchId);
        User user = userRepository.findById(userId).orElseThrow();
        
        if (match.getStatus() != Match.MatchStatus.SCHEDULED) {
            throw new RuntimeException("Cannot join unscheduled match");
        }

        // Check if user has already joined
        if (matchParticipantRepository.existsByMatchIdAndUserId(matchId, userId)) {
            throw new RuntimeException("ALREADY_PARTICIPATING: User has already joined this match");
        }

        // Type specific checks
        if (match instanceof TournamentMatch) {
            TournamentMatch tm = (TournamentMatch) match;
            if (!teamId.equals(tm.getHomeTeamId()) && !teamId.equals(tm.getAwayTeamId())) {
                throw new RuntimeException("Invalid team for this match");
            }
            if (teamId.equals(tm.getHomeTeamId())) {
                if (tm.getHomeTeamSpotsAvailable() <= 0) throw new RuntimeException("Home team full");
                tm.incrementHomeTeamParticipants();
            } else {
                if (tm.getAwayTeamSpotsAvailable() <= 0) throw new RuntimeException("Away team full");
                tm.incrementAwayTeamParticipants();
            }
        }

        MatchParticipant participant = new MatchParticipant();
        participant.setMatch(match);
        participant.setUser(user);
        participant.setTeamId(teamId);
        matchParticipantRepository.save(participant);

        return matchRepository.save(match);
    }

    @Transactional
    public Match leaveMatch(Long matchId, Long userId) {
        Match match = getById(matchId);
        MatchParticipant participant = matchParticipantRepository.findByMatchIdAndUserId(matchId, userId)
                .orElseThrow(() -> new RuntimeException("User not participating"));

        if (match instanceof TournamentMatch) {
            TournamentMatch tm = (TournamentMatch) match;
            if (participant.getTeamId().equals(tm.getHomeTeamId())) {
                tm.decrementHomeTeamParticipants();
            } else {
                tm.decrementAwayTeamParticipants();
            }
        } else {
            match.decrementHomeTeamParticipants();
        }

        matchParticipantRepository.delete(participant);
        return matchRepository.save(match);
    }

    public Match update(Long id, Match updated) {
        Match existing = getById(id);
        existing.setMatchDate(updated.getMatchDate());
        existing.setHomeScore(updated.getHomeScore());
        existing.setAwayScore(updated.getAwayScore());
        existing.setStatus(updated.getStatus());
        
        if (existing instanceof TournamentMatch && updated instanceof TournamentMatch) {
            TournamentMatch etm = (TournamentMatch) existing;
            TournamentMatch utm = (TournamentMatch) updated;
            etm.setHomeTeamId(utm.getHomeTeamId());
            etm.setAwayTeamId(utm.getAwayTeamId());
        } else if (existing instanceof CasualMatch && updated instanceof CasualMatch) {
            CasualMatch ecm = (CasualMatch) existing;
            CasualMatch ucm = (CasualMatch) updated;
            ecm.setSkillLevel(ucm.getSkillLevel());
            ecm.setDescription(ucm.getDescription());
        }
        
        return matchRepository.save(existing);
    }

    public void delete(Long id) {
        matchRepository.deleteById(id);
    }

    public List<Match> findWithFilters(String teamName, Match.MatchStatus status, Long tournamentId, LocalDateTime startDate, LocalDateTime endDate) {
        return tournamentMatchRepository.findWithFilters(teamName, status, tournamentId, startDate, endDate).stream()
                .map(m -> (Match) m)
                .collect(Collectors.toList());
    }

    public List<Match> searchByTeamName(String teamName) {
        return tournamentMatchRepository.searchByTeamName(teamName).stream()
                .map(m -> (Match) m)
                .collect(Collectors.toList());
    }

    public List<Match> filterByStatus(Match.MatchStatus status) {
        return matchRepository.findByStatus(status);
    }

    public List<Match> filterByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return matchRepository.findByDateRange(startDate, endDate);
    }

    public List<Match> getMatchesWithAvailableSpots() {
        return matchRepository.findMatchesWithAvailableSpots().stream()
                .filter(m -> m instanceof CasualMatch)
                .collect(Collectors.toList());
    }

    public List<Match> getMatchesFull() {
        return matchRepository.findMatchesFull().stream()
                .filter(m -> m instanceof CasualMatch)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public List<Map<String, Object>> getUserJoinedMatches(Long userId) {
        System.out.println("[MatchService] Loading joined matches for user ID: " + userId);
        var participations = matchParticipantRepository.findByUserId(userId);
        System.out.println("[MatchService] Found " + participations.size() + " matches joined by user " + userId);
        
        return participations.stream()
                .map(p -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("matchId", p.getMatch().getId());
                    map.put("teamId", p.getTeamId());
                    return map;
                })
                .collect(Collectors.toList());
    }
    private void enrichTeamNames(Match match) {
        System.out.println("[MatchService] Enriching names for Match ID: " + match.getId() + " - Type: " + match.getClass().getSimpleName());
        
        if (match.getHomeTeamId() != null) {
            java.util.Optional<Team> teamOpt = teamRepository.findById(match.getHomeTeamId());
            System.out.println("[MatchService DEBUG] Lookup HomeTeam ID: " + match.getHomeTeamId() + " -> Found? " + teamOpt.isPresent());
            teamOpt.ifPresent(t -> {
                match.setHomeTeamName(t.getName());
                System.out.println("[MatchService] Resolved Home Name: " + t.getName() + " for ID: " + match.getHomeTeamId());
            });
        }

        if (match.getAwayTeamId() != null) {
            teamRepository.findById(match.getAwayTeamId()).ifPresent(t -> {
                match.setAwayTeamName(t.getName());
                System.out.println("[MatchService] Resolved Away Name: " + t.getName() + " for ID: " + match.getAwayTeamId());
            });
        }
        
        // Fallbacks for display
        if (match.getHomeTeamName() == null) match.setHomeTeamName("Home Team");
        if (match.getAwayTeamName() == null) match.setAwayTeamName("Away Team");
    }
}
