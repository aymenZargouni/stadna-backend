package tn.stadna.project.controller.eventManagementController;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.CasualMatch;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.SkillLevel;
import tn.stadna.project.services.eventServices.MatchService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    // Get all matches with optional filters
    @GetMapping
    public ResponseEntity<List<Match>> getAll(
            @RequestParam(required = false) String teamSearch,
            @RequestParam(required = false) Match.MatchStatus status,
            @RequestParam(required = false) Long tournamentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) String availability) {

        List<Match> matches;

        // If availability filter is provided
        if ("available".equalsIgnoreCase(availability)) {
            matches = matchService.getMatchesWithAvailableSpots();
        } else if ("full".equalsIgnoreCase(availability)) {
            matches = matchService.getMatchesFull();
        }
        // If team search or other filters provided
        else if (teamSearch != null || status != null || tournamentId != null || startDate != null || endDate != null) {
            matches = matchService.findWithFilters(teamSearch, status, tournamentId, startDate, endDate);
        } else {
            matches = matchService.getAll();
        }

        return ResponseEntity.ok(matches);
    }

    // Search matches by team name only
    @GetMapping("/search")
    public ResponseEntity<List<Match>> searchByTeamName(@RequestParam String teamName) {
        return ResponseEntity.ok(matchService.searchByTeamName(teamName));
    }

    // Filter by status
    @GetMapping("/filter/status/{status}")
    public ResponseEntity<List<Match>> filterByStatus(@PathVariable Match.MatchStatus status) {
        return ResponseEntity.ok(matchService.filterByStatus(status));
    }

    // Filter by date range
    @GetMapping("/filter/dates")
    public ResponseEntity<List<Match>> filterByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        return ResponseEntity.ok(matchService.filterByDateRange(startDate, endDate));
    }

    // Filter matches with available spots
    @GetMapping("/filter/available-spots")
    public ResponseEntity<List<Match>> getMatchesWithAvailableSpots() {
        return ResponseEntity.ok(matchService.getMatchesWithAvailableSpots());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Match> getById(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.getById(id));
    }

    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<Match>> getByTournament(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(matchService.getByTournament(tournamentId));
    }

    @GetMapping("/casual")
    public ResponseEntity<List<Match>> getCasualMatches() {
        return ResponseEntity.ok(matchService.getCasualMatches());
    }

    // Create casual match
    @PostMapping("/casual")
    public ResponseEntity<Match> createCasualMatch(@RequestBody Map<String, Object> request) {
        try {
            CasualMatch match = new CasualMatch();
            match.setMatchDate(LocalDateTime.parse((String) request.get("matchDate")));
            match.setMatchType(Match.MatchType.CASUAL);
            match.setCreatorUserId(((Number) request.get("creatorUserId")).longValue());
            
            if (request.containsKey("skillLevel")) {
                match.setSkillLevel(SkillLevel.valueOf((String) request.get("skillLevel")));
            }
            
            if (request.containsKey("isPrivate")) {
                match.setIsPrivate((Boolean) request.get("isPrivate"));
                if (match.getIsPrivate()) {
                    match.setMatchCode((String) request.get("matchCode"));
                }
            }
            
            if (request.containsKey("description")) {
                match.setDescription((String) request.get("description"));
            }


            String teamName = (String) request.get("teamName");
            String address = (String) request.get("address");
            Double latitude = request.get("latitude") != null ? ((Number) request.get("latitude")).doubleValue() : null;
            Double longitude = request.get("longitude") != null ? ((Number) request.get("longitude")).doubleValue() : null;
            Long creatorUserId = ((Number) request.get("creatorUserId")).longValue();
            Long stadiumId = request.get("stadiumId") != null ? ((Number) request.get("stadiumId")).longValue() : null;
            
            Match createdMatch = matchService.createCasualMatch(match, creatorUserId, teamName, address, latitude, longitude, stadiumId);
            return ResponseEntity.ok(createdMatch);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }

    // Join casual match
    @PostMapping("/{id}/join-casual")
    public ResponseEntity<Match> joinCasualMatch(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        Long userId = ((Number) request.get("userId")).longValue();
        String side = (String) request.get("side");
        String matchCode = (String) request.get("matchCode");
        String teamName = (String) request.get("teamName");
        
        Match updatedMatch = matchService.joinCasualMatch(id, userId, side, matchCode, teamName);
        return ResponseEntity.ok(updatedMatch);
    }

    @PostMapping
    public ResponseEntity<Match> create(@RequestBody Match match) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.create(match));
    }

    @PostMapping("/tournament/{tournamentId}")
    public ResponseEntity<Match> createForTournament(@PathVariable Long tournamentId, @RequestBody Match match) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.create(match, tournamentId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Match> update(@PathVariable Long id, @RequestBody Match match) {
        return ResponseEntity.ok(matchService.update(id, match));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        matchService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<Match> joinMatch(@PathVariable Long id, @RequestBody Map<String, Long> request) {
        System.out.println("Received join request for match ID: " + id);
        System.out.println("Request body: " + request);
        
        Long userId = request.get("userId");
        Long teamId = request.get("teamId");
        
        System.out.println("Extracted userId from request: " + userId);
        System.out.println("Extracted teamId from request: " + teamId);
        
        if (teamId == null) {
            return ResponseEntity.badRequest().body(null);
        }
        
        Match updatedMatch = matchService.joinMatch(id, userId, teamId);
        System.out.println("User " + userId + " joined match " + id + " on team " + teamId);
        
        return ResponseEntity.ok(updatedMatch);
    }

    @PostMapping("/{id}/leave")
    public ResponseEntity<Match> leaveMatch(@PathVariable Long id, @RequestBody Map<String, Long> request) {
        System.out.println("Received leave request for match ID: " + id);
        System.out.println("Request body: " + request);
        
        Long userId = request.get("userId");
        System.out.println("Extracted userId from request: " + userId);
        
        Match updatedMatch = matchService.leaveMatch(id, userId);
        System.out.println("User " + userId + " left match " + id);
        
        return ResponseEntity.ok(updatedMatch);
    }

    @GetMapping("/user/{userId}/joined")
    public ResponseEntity<List<Map<String, Object>>> getUserJoinedMatches(@PathVariable Long userId) {
        System.out.println("Getting joined matches for user: " + userId);
        List<Map<String, Object>> joinedMatches = matchService.getUserJoinedMatches(userId);
        return ResponseEntity.ok(joinedMatches);
    }
}