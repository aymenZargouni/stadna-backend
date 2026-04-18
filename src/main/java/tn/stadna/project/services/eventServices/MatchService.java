package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.MatchParticipant;
import tn.stadna.project.entities.Team;
import tn.stadna.project.entities.Tournament;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.MatchParticipantRepository;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.repository.TeamRepository;
import tn.stadna.project.repository.TournamentRepository;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.MatchProbabilityClient;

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
    private final TeamRepository teamRepository;
    private final tn.stadna.project.repository.MatchLocationRepository matchLocationRepository;
    private final MatchProbabilityClient probabilityClient;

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

    // Filter matches by type
    public List<Match> getByMatchType(Match.MatchType matchType) {
        return matchRepository.findByMatchType(matchType);
    }

    // Get casual matches
    public List<Match> getCasualMatches() {
        List<Match> casualMatches = getByMatchType(Match.MatchType.CASUAL);
        // Process ML Weather & Traffic Probabilities
        for (Match match : casualMatches) {
            
            tn.stadna.project.entities.MatchLocation loc = matchLocationRepository.findByMatchId(match.getId()).orElse(null);
            if(loc != null && loc.getLatitude() != null && loc.getLongitude() != null) {
                match.setLatitude(loc.getLatitude().doubleValue());
                match.setLongitude(loc.getLongitude().doubleValue());
            }

            if (match.getStatus() == Match.MatchStatus.SCHEDULED) {
                MatchProbabilityClient.MLProbabilityResponse response = probabilityClient.getProbability(match);
                System.out.println("--- ML DEBUG --- Match ID: " + match.getId());
                System.out.println("Flask Returned Probability: " + response.getProbability());
                System.out.println("Flask Returned Verdict: " + response.getVerdict());
                match.setOccurrenceProbability(response.getProbability());
                match.setSafetyWarning(response.getVerdict());
            }
        }
        return casualMatches;
    }

    @Transactional
    public Match createCasualMatch(Match match, Long creatorUserId, String teamName, String address, Double lat, Double lon, Integer maxDist) {
        System.out.println("Creating casual match with teamName: " + teamName);
        
        if (match.getMatchType() != Match.MatchType.CASUAL) {
            throw new RuntimeException("Match type must be CASUAL");
        }

        // --- GEOSPATIAL COLLISION AVOIDANCE ---
        // Ensures no two matches are booked at the exact same coordinates within a 2-hour timeframe
        if (match.getMatchDate() != null && lat != null && lon != null) {
            java.time.LocalDateTime twoHoursBefore = match.getMatchDate().minusHours(2);
            java.time.LocalDateTime twoHoursAfter = match.getMatchDate().plusHours(2);
            List<Match> nearbyMatches = filterByDateRange(twoHoursBefore, twoHoursAfter);

            for (Match existingMatch : nearbyMatches) {
                if (existingMatch.getStatus() == Match.MatchStatus.SCHEDULED) {
                    tn.stadna.project.entities.MatchLocation existingLoc = matchLocationRepository.findByMatchId(existingMatch.getId()).orElse(null);
                    if (existingLoc != null && existingLoc.getLatitude() != null && existingLoc.getLongitude() != null) {
                        // Compare floats/doubles with epsilon if needed, but exact equality works for Leaflet pinned coordinates
                        if (existingLoc.getLatitude().doubleValue() == lat && existingLoc.getLongitude().doubleValue() == lon) {
                            throw new RuntimeException("LOCATION_BOOKED: Another active match is already scheduled at this exact stadium during this time block. Please select a time at least 2 hours apart.");
                        }
                    }
                }
            }
        }

        User user = userRepository.findById(creatorUserId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + creatorUserId));

        // Create team with the provided name
        Team newTeam = new Team();
        newTeam.setName(teamName);
        newTeam.setCaptainId(creatorUserId);
        teamRepository.save(newTeam);

        // Assign team to home team
        match.setHomeTeamId(newTeam.getId());
        match.setStatus(Match.MatchStatus.SCHEDULED);
        match.setMaxPlayersPerTeam(6);
        match.setHomeTeamParticipants(0);
        match.setAwayTeamParticipants(0);
        
        Match savedMatch = matchRepository.save(match);

        // Save Location
        tn.stadna.project.entities.MatchLocation location = new tn.stadna.project.entities.MatchLocation();
        location.setMatch(savedMatch);
        location.setAddress(address);
        if (lat != null) location.setLatitude(java.math.BigDecimal.valueOf(lat));
        if (lon != null) location.setLongitude(java.math.BigDecimal.valueOf(lon));
        location.setMaxDistanceKm(maxDist != null ? maxDist : 50);
        matchLocationRepository.save(location);

        // Automatically join the creator to the home team
        MatchParticipant participant = new MatchParticipant();
        participant.setMatch(savedMatch);
        participant.setUser(user);
        participant.setTeamId(newTeam.getId());
        matchParticipantRepository.save(participant);

        savedMatch.incrementHomeTeamParticipants();
        return matchRepository.save(savedMatch);
    }

    // Join casual match (user chooses home or away side)
    @Transactional
    public Match joinCasualMatch(Long matchId, Long userId, String side, String matchCode, String teamName) {
        Match match = getById(matchId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        // Validate it's a casual match
        if (match.getMatchType() != Match.MatchType.CASUAL) {
            throw new RuntimeException("This is not a casual match");
        }

        // Check if match is scheduled
        if (match.getStatus() != Match.MatchStatus.SCHEDULED) {
            throw new RuntimeException("Cannot join match that is not scheduled");
        }

        // Check if user has already joined
        if (matchParticipantRepository.existsByMatchIdAndUserId(matchId, userId)) {
            throw new RuntimeException("User has already joined this match");
        }

        // Validate match code for private matches
        if (match.getIsPrivate()) {
            if (matchCode == null || !matchCode.equals(match.getMatchCode())) {
                throw new RuntimeException("Invalid match code. This is a private match.");
            }
        }

        // Validate side
        if (!"home".equalsIgnoreCase(side) && !"away".equalsIgnoreCase(side)) {
            throw new RuntimeException("Invalid side. Must be 'home' or 'away'");
        }

        boolean joiningHome = "home".equalsIgnoreCase(side);

        // Prevent team creation if the side already has a named team (not temporary ID)
        Long existingTeamId = joiningHome ? match.getHomeTeamId() : match.getAwayTeamId();
        if (teamName != null && !teamName.trim().isEmpty()) {
            if (existingTeamId != null && existingTeamId > 2) {
                throw new RuntimeException("Cannot create a team for this side. A team already exists.");
            }
        }

        // Create team if teamName is provided and no team exists yet
        Long teamId;
        if (teamName != null && !teamName.trim().isEmpty() && existingTeamId == null) {
            System.out.println("Creating new team with name: " + teamName);
            Team newTeam = new Team();
            newTeam.setName(teamName);
            newTeam.setCaptainId(userId);
            teamRepository.save(newTeam);
            teamId = newTeam.getId();
            System.out.println("Team created with ID: " + teamId);
            
            // Assign team to match
            if (joiningHome) {
                match.setHomeTeamId(teamId);
                System.out.println("Assigned team ID " + teamId + " to home team");
            } else {
                match.setAwayTeamId(teamId);
                System.out.println("Assigned team ID " + teamId + " to away team");
            }
        } else {
            // Use existing team or temporary ID
            teamId = existingTeamId;
            if (teamId == null) {
                teamId = joiningHome ? 1L : 2L; // Use temporary IDs if no team exists
            }
            System.out.println("Using existing team ID or temporary ID: " + teamId);
        }

        // Check spots availability
        if (joiningHome) {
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

        // Create participant record
        MatchParticipant participant = new MatchParticipant();
        participant.setMatch(match);
        participant.setUser(user);
        participant.setTeamId(teamId);
        matchParticipantRepository.save(participant);

        return matchRepository.save(match);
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
        // For casual matches, we use 1L for home, 2L for away as temporary IDs
        if (match.getMatchType() == Match.MatchType.CASUAL) {
            if (teamId.equals(1L)) {
                System.out.println("Decrementing home team participants (casual)");
                match.decrementHomeTeamParticipants();
            } else if (teamId.equals(2L)) {
                System.out.println("Decrementing away team participants (casual)");
                match.decrementAwayTeamParticipants();
            } else if (teamId.equals(match.getHomeTeamId())) {
                System.out.println("Decrementing home team participants (casual with actual team)");
                match.decrementHomeTeamParticipants();
            } else if (teamId.equals(match.getAwayTeamId())) {
                System.out.println("Decrementing away team participants (casual with actual team)");
                match.decrementAwayTeamParticipants();
            }
        } else {
            // For tournament matches
            if (teamId.equals(match.getHomeTeamId())) {
                System.out.println("Decrementing home team participants (tournament)");
                match.decrementHomeTeamParticipants();
            } else if (teamId.equals(match.getAwayTeamId())) {
                System.out.println("Decrementing away team participants (tournament)");
                match.decrementAwayTeamParticipants();
            }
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
