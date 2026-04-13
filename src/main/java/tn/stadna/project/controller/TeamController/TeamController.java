package tn.stadna.project.controller.TeamController;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.*;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.TeamService.TeamService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService    service;
    private final UserRepository userRepository;

    public TeamController(TeamService service, UserRepository userRepository) {
        this.service        = service;
        this.userRepository = userRepository;
    }

    // =========================================================
    //  CRUD ORIGINAL — INCHANGÉ
    // =========================================================

    @GetMapping
    public List<Team> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public Team getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    public Team create(@Valid @RequestBody Team team) {
        return service.create(team);
    }

    @GetMapping("/my-teams/{userId}")
    public List<Team> getMyTeams(@PathVariable Long userId) {
        return service.getTeamsByCaptain(userId);
    }

    @PutMapping("/{id}")
    public Team update(@PathVariable Long id, @Valid @RequestBody Team team) {
        return service.update(id, team);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    // =========================================================
    //  CYCLE DE VIE — NOUVEAUX ENDPOINTS
    // =========================================================

    /**
     * POST /api/teams/with-match
     * Crée une équipe liée à un match.
     * Body : { "name": "Team Alpha", "captainId": 1, "matchId": 5 }
     */
    @PostMapping("/with-match")
    public ResponseEntity<Team> createWithMatch(@RequestBody CreateTeamRequest req) {
        Team created = service.createWithMatch(req.name(), req.captainId(), req.matchId());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * POST /api/teams/{id}/members
     * Ajoute un membre à une équipe ACTIVE (max 7).
     * Body : { "userId": 3, "position": "CM" }
     */
    @PostMapping("/{id}/members")
    public ResponseEntity<TeamMember> addMember(@PathVariable Long id,
                                                @RequestBody AddMemberRequest req) {
        TeamMember member = service.addMember(id, req.userId(), req.position());
        return ResponseEntity.status(HttpStatus.CREATED).body(member);
    }

    /**
     * GET /api/teams/{id}/members
     * Retourne les membres actifs d'une équipe.
     */
    @GetMapping("/{id}/members")
    public ResponseEntity<List<TeamMember>> getMembers(@PathVariable Long id) {
        return ResponseEntity.ok(service.getMembers(id));
    }

    /**
     * PATCH /api/teams/{id}/start
     * Passe l'équipe ACTIVE → IN_MATCH manuellement.
     */
    @PatchMapping("/{id}/start")
    public ResponseEntity<Team> startMatch(@PathVariable Long id) {
        return ResponseEntity.ok(service.startMatch(id));
    }

    /**
     * PATCH /api/teams/{id}/close
     * Ferme l'équipe manuellement + libère membres + met à jour le classement.
     * Body (optionnel) : { "homeScore": 2, "awayScore": 1 }
     */
    @PatchMapping("/{id}/close")
    public ResponseEntity<Team> closeTeam(@PathVariable Long id,
                                          @RequestBody(required = false) CloseTeamRequest req) {
        Integer home = req != null ? req.homeScore() : null;
        Integer away = req != null ? req.awayScore() : null;
        return ResponseEntity.ok(service.closeTeam(id, home, away));
    }
    /**
     * PATCH /api/teams/{id}/link-match/{matchId}
     * Lie un match à une équipe existante.
     */
    @PatchMapping("/{id}/link-match/{matchId}")
    public ResponseEntity<Team> linkMatch(@PathVariable Long id,
                                          @PathVariable Long matchId) {
        return ResponseEntity.ok(service.linkMatch(id, matchId));
    }

    /**
     * GET /api/teams/status/{status}
     * Filtre les équipes par statut : ACTIVE | IN_MATCH | CLOSED
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Team>> getByStatus(@PathVariable Team.TeamStatus status) {
        return ResponseEntity.ok(service.getByStatus(status));
    }

    /**
     * GET /api/teams/rankings
     * Classement général trié par points décroissants.
     */
    @GetMapping("/rankings")
    public ResponseEntity<List<TeamRanking>> getRankings() {
        return ResponseEntity.ok(service.getRankings());
    }

    /**
     * GET /api/teams/matches/scheduled
     * Liste des matchs disponibles (statut SCHEDULED).
     */
    @GetMapping("/matches/scheduled")
    public ResponseEntity<List<Match>> getScheduledMatches() {
        return ResponseEntity.ok(service.getScheduledMatches());
    }
    @GetMapping("/calendar")
    public ResponseEntity<List<Map<String, Object>>> getCalendar() {
        return ResponseEntity.ok(service.getCalendarEvents());
    }

    /**
     * GET /api/teams/{id}/status
     * Retourne le statut actuel d'une équipe (pour polling Angular).
     */
    @GetMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> getTeamStatus(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTeamStatus(id));
    }

    // =========================================================
    //  RECORDS — Corps des requêtes JSON
    // =========================================================

    record CreateTeamRequest(String name, Long captainId, Long matchId) {}

    record AddMemberRequest(Long userId, Position position) {}

    record CloseTeamRequest(Integer homeScore, Integer awayScore) {}
}