package tn.stadna.project.controller.TeamController;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.*;
import tn.stadna.project.repository.MatchParticipantRepository;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.TeamService.TeamMLService;
import tn.stadna.project.services.TeamService.TeamService;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService                service;
    private final UserRepository             userRepository;
    private final TeamMLService              teamMLService;
    private final MatchParticipantRepository participantRepo;

    public TeamController(TeamService service,
                          UserRepository userRepository,
                          TeamMLService teamMLService,
                          MatchParticipantRepository participantRepo) {
        this.service         = service;
        this.userRepository  = userRepository;
        this.teamMLService   = teamMLService;
        this.participantRepo = participantRepo;
    }

    // =========================================================
    //  CRUD
    // =========================================================

    @GetMapping
    public List<Team> getAll() { return service.getAll(); }

    @GetMapping("/{id}")
    public Team getById(@PathVariable Long id) { return service.getById(id); }

    @PostMapping
    public Team create(@Valid @RequestBody Team team) { return service.create(team); }

    @GetMapping("/my-teams/{userId}")
    public List<Team> getMyTeams(@PathVariable Long userId) {
        return service.getTeamsByCaptain(userId);
    }

    @PutMapping("/{id}")
    public Team update(@PathVariable Long id, @Valid @RequestBody Team team) {
        return service.update(id, team);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) { service.delete(id); }

    // =========================================================
    //  CYCLE DE VIE
    // =========================================================

    @PostMapping("/with-match")
    public ResponseEntity<Team> createWithMatch(@RequestBody CreateTeamRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createWithMatch(req.name(), req.captainId(), req.matchId()));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<TeamMember> addMember(@PathVariable Long id,
                                                @RequestBody AddMemberRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addMember(id, req.userId(), req.position()));
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<List<TeamMember>> getMembers(@PathVariable Long id) {
        return ResponseEntity.ok(service.getMembers(id));
    }

    @PatchMapping("/{id}/start")
    public ResponseEntity<Team> startMatch(@PathVariable Long id) {
        return ResponseEntity.ok(service.startMatch(id));
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<Team> closeTeam(@PathVariable Long id,
                                          @RequestBody(required = false) CloseTeamRequest req) {
        Integer home = req != null ? req.homeScore() : null;
        Integer away = req != null ? req.awayScore() : null;
        return ResponseEntity.ok(service.closeTeam(id, home, away));
    }

    @PatchMapping("/{id}/link-match/{matchId}")
    public ResponseEntity<Team> linkMatch(@PathVariable Long id,
                                          @PathVariable Long matchId) {
        return ResponseEntity.ok(service.linkMatch(id, matchId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<Team>> getByStatus(@PathVariable Team.TeamStatus status) {
        return ResponseEntity.ok(service.getByStatus(status));
    }

    @GetMapping("/rankings")
    public ResponseEntity<List<TeamRanking>> getRankings() {
        return ResponseEntity.ok(service.getRankings());
    }

    @GetMapping("/matches/scheduled")
    public ResponseEntity<List<Match>> getScheduledMatches() {
        return ResponseEntity.ok(service.getScheduledMatches());
    }

    @GetMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> getTeamStatus(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTeamStatus(id));
    }

    // =========================================================
    //  GÉO
    // =========================================================

    @GetMapping("/nearby")
    public ResponseEntity<List<Map<String, Object>>> getNearbyTeams(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "10") double radius) {
        return ResponseEntity.ok(service.getNearbyTeams(lat, lng, radius));
    }

    @GetMapping("/explore")
    public ResponseEntity<List<Map<String, Object>>> exploreTeams() {
        return ResponseEntity.ok(service.getExploreTeams());
    }

    // =========================================================
    //  DISPONIBILITÉ JOUEURS
    // =========================================================

    @GetMapping("/{id}/available-players")
    public ResponseEntity<List<Map<String, Object>>> getAvailablePlayers(
            @PathVariable Long id) {
        return ResponseEntity.ok(service.getAvailablePlayersForTeam(id));
    }

    // =========================================================
    //  SMART CALENDAR
    // =========================================================

    @GetMapping("/calendar")
    public ResponseEntity<List<Map<String, Object>>> getCalendar() {
        return ResponseEntity.ok(service.getCalendarEvents());
    }

    @GetMapping("/calendar/weekly")
    public ResponseEntity<Map<String, Object>> getWeeklyCalendar() {
        return ResponseEntity.ok(service.getWeeklyCalendar());
    }

    // =========================================================
    //  DASHBOARD
    // =========================================================

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(service.getDashboard());
    }

    // =========================================================
    //  ML — Strength
    // =========================================================

    @GetMapping("/{id}/strength")
    public ResponseEntity<Map<String, Object>> getTeamStrength(@PathVariable Long id) {
        Team team    = service.getById(id);
        int  season  = java.time.LocalDate.now().getYear();
        List<TeamRanking> rankings = team.getRankings();

        if (rankings == null || rankings.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                    "teamId",   team.getId(),
                    "teamName", team.getName(),
                    "strength", "No data",
                    "source",   "No ranking available",
                    "message",  "Play at least one match to get a strength prediction"
            ));
        }

        TeamRanking ranking = rankings.stream()
                .filter(r -> r.getSeason() == season)
                .findFirst()
                .orElse(rankings.get(rankings.size() - 1));

        String strength = teamMLService.predictStrength(
                ranking.getPoints(), ranking.getPosition(),
                ranking.getMatchesPlayed(), ranking.getWins(),
                ranking.getGoalDifference()
        );

        Map<String, Object> stats = Map.of(
                "season",         ranking.getSeason(),
                "matchesPlayed",  ranking.getMatchesPlayed(),
                "wins",           ranking.getWins(),
                "points",         ranking.getPoints(),
                "goalDifference", ranking.getGoalDifference(),
                "position",       ranking.getPosition()
        );

        return ResponseEntity.ok(Map.of(
                "teamId",   team.getId(),
                "teamName", team.getName(),
                "strength", strength,
                "source",   "ML (RandomForest via Flask)",
                "stats",    stats
        ));
    }

    // =========================================================
    //  HISTORIQUE — CORRECTIONS DES 2 ENDPOINTS MANQUANTS
    //
    //  PROBLÈME RÉSOLU :
    //  - GET /api/teams/{id}/history         → existe dans service ✅
    //  - GET /api/teams/history/user/{userId} → MANQUAIT → ajouté ici ✅
    // =========================================================

    /**
     * GET /api/teams/{id}/history
     * Retourne l'historique des matchs joués par une équipe.
     */
    @GetMapping("/{id}/history")
    public ResponseEntity<List<Map<String, Object>>> getTeamHistory(
            @PathVariable Long id) {
        return ResponseEntity.ok(service.getTeamHistory(id));
    }

    /**
     * GET /api/teams/history/user/{userId}
     *
     * ENDPOINT QUI MANQUAIT — causait le 404.
     * Retourne l'historique de tous les matchs joués par un utilisateur
     * (via MatchParticipant).
     */
    @GetMapping("/history/user/{userId}")
    public ResponseEntity<List<Map<String, Object>>> getUserHistory(
            @PathVariable Long userId) {

        // Récupérer toutes les participations de cet utilisateur
        List<MatchParticipant> participations =
                participantRepo.findByUserIdOrderByIdDesc(userId);

        List<Map<String, Object>> result = participations.stream().map(p -> {
            Match match = p.getMatch();
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("matchId",   match.getId());
            entry.put("matchDate", match.getMatchDate());
            entry.put("homeScore", match.getHomeScore());
            entry.put("awayScore", match.getAwayScore());
            entry.put("status",    match.getStatus());
            entry.put("teamId",    p.getTeamId());

            // Nom de l'équipe si encore existante
            if (p.getTeamId() != null) {
                try {
                    Team team = service.getById(p.getTeamId());
                    entry.put("teamName", team.getName());
                } catch (Exception e) {
                    entry.put("teamName", "Team #" + p.getTeamId());
                }
            }

            return entry;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    // =========================================================
    //  RECORDS
    // =========================================================

    record CreateTeamRequest(String name, Long captainId, Long matchId) {}
    record AddMemberRequest(Long userId, Position position) {}
    record CloseTeamRequest(Integer homeScore, Integer awayScore) {}
}