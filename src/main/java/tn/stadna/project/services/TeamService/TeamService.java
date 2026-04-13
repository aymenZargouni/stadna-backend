package tn.stadna.project.services.TeamService;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.Team;
import tn.stadna.project.entities.TeamMember;
import tn.stadna.project.entities.TeamRanking;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.repository.TeamMemberRepository;
import tn.stadna.project.repository.TeamRankingRepository;
import tn.stadna.project.repository.TeamRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TeamService {

    private final TeamRepository        repo;
    private final MatchRepository       matchRepo;
    private final TeamMemberRepository  memberRepo;
    private final TeamRankingRepository rankingRepo;

    public TeamService(TeamRepository repo,
                       MatchRepository matchRepo,
                       TeamMemberRepository memberRepo,
                       TeamRankingRepository rankingRepo) {
        this.repo        = repo;
        this.matchRepo   = matchRepo;
        this.memberRepo  = memberRepo;
        this.rankingRepo = rankingRepo;
    }

    // =========================================================
    //  MÉTHODES ORIGINALES — INCHANGÉES
    // =========================================================

    public List<Team> getAll() { return repo.findAll(); }

    public Team getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Team not found"));
    }

    public Team create(Team team) {
        if (repo.findByName(team.getName()).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Team name already exists");
        }
        // Forcer les valeurs par défaut — @Builder.Default ne s'applique pas avec Jackson
        if (team.getStatus() == null) {
            team.setStatus(Team.TeamStatus.ACTIVE);
        }
        if (team.getMaxMembers() == null || team.getMaxMembers() <= 0) {
            team.setMaxMembers(7);
        }
        return repo.save(team);
    }

    public Team update(Long id, Team payload) {
        Team existing = getById(id);
        existing.setName(payload.getName());
        existing.setCaptainId(payload.getCaptainId());
        return repo.save(existing);
    }

    public List<Team> getTeamsByCaptain(Long captainId) {
        return repo.findByCaptainId(captainId);
    }

    public void delete(Long id) { repo.deleteById(id); }

    // =========================================================
    //  CYCLE DE VIE
    // =========================================================

    public Team createWithMatch(String name, Long captainId, Long matchId) {
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));

        if (match.getStatus() != Match.MatchStatus.SCHEDULED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This match is no longer available (status: " + match.getStatus() + ")");
        }

        boolean captainBusy = memberRepo.existsByUserIdAndTeam_StatusIn(
                captainId, List.of(Team.TeamStatus.ACTIVE, Team.TeamStatus.IN_MATCH));
        if (captainBusy) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You are already in an active or ongoing team");
        }

        if (repo.findByName(name).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Team name already exists");
        }

        Team team = Team.builder()
                .name(name)
                .captainId(captainId)
                .matchId(matchId)
                .status(Team.TeamStatus.ACTIVE)
                .maxMembers(7)
                .build();
        team = repo.save(team);

        memberRepo.save(TeamMember.builder()
                .teamId(team.getId())
                .userId(captainId)
                .position(tn.stadna.project.entities.Position.GK)
                .isActive(true)
                .build());

        return team;
    }

    public TeamMember addMember(Long teamId, Long userId,
                                tn.stadna.project.entities.Position position) {
        Team team = getById(teamId);

        if (team.getStatus() != Team.TeamStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Team is no longer accepting members (status: " + team.getStatus() + ")");
        }

        long count = memberRepo.countByTeamIdAndIsActiveTrue(teamId);
        if (count >= team.getMaxMembers()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Team is full (" + team.getMaxMembers() + "/" + team.getMaxMembers() + ")");
        }

        boolean busy = memberRepo.existsByUserIdAndTeam_StatusIn(
                userId, List.of(Team.TeamStatus.ACTIVE, Team.TeamStatus.IN_MATCH));
        if (busy) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This player is already in an active or ongoing team");
        }

        return memberRepo.save(TeamMember.builder()
                .teamId(teamId).userId(userId).position(position).isActive(true).build());
    }

    public List<TeamMember> getMembers(Long teamId) {
        getById(teamId);
        return memberRepo.findByTeamIdAndIsActiveTrue(teamId);
    }

    // Gardé pour appel manuel depuis le controller (bouton Start)
    public Team startMatch(Long teamId) {
        Team team = getById(teamId);
        if (team.getStatus() != Team.TeamStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Cannot start: team is not ACTIVE");
        }
        if (team.getMatchId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No match linked to this team");
        }
        team.setStatus(Team.TeamStatus.IN_MATCH);
        return repo.save(team);
    }

    @Transactional
    public Team closeTeam(Long teamId, Integer homeScore, Integer awayScore) {
        Team team = getById(teamId);

        if (team.getStatus() == Team.TeamStatus.CLOSED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Team is already closed");
        }

        // 1. Fermer l'équipe
        team.setStatus(Team.TeamStatus.CLOSED);
        team = repo.save(team);

        // 2. Supprimer physiquement TOUS les membres (actifs + pending)
        memberRepo.deleteAllByTeamId(teamId);

        // 3. Mettre à jour le classement
        updateRanking(team, homeScore, awayScore);

        return team;
    }

    public Team linkMatch(Long teamId, Long matchId) {
        Team team = getById(teamId);
        if (team.getStatus() == Team.TeamStatus.CLOSED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot link: team is closed");
        }
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found"));
        if (match.getStatus() != Match.MatchStatus.SCHEDULED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This match is no longer available (status: " + match.getStatus() + ")");
        }
        team.setMatchId(matchId);
        return repo.save(team);
    }

    public List<Team> getByStatus(Team.TeamStatus status) {
        return repo.findByStatus(status);
    }

    public List<TeamRanking> getRankings() {
        return rankingRepo.findAllByOrderByPointsDesc();
    }

    public List<Match> getScheduledMatches() {
        return matchRepo.findByStatus(Match.MatchStatus.SCHEDULED);
    }

    public List<Map<String, Object>> getCalendarEvents() {
        List<Match> matches = matchRepo.findAll();
        return matches.stream().map(m -> {
            Map<String, Object> event = new HashMap<>();
            event.put("matchId",   m.getId());
            event.put("matchDate", m.getMatchDate());
            event.put("status",    m.getStatus());
            event.put("homeScore", m.getHomeScore());
            event.put("awayScore", m.getAwayScore());
            List<Team> linkedTeams = repo.findAll().stream()
                    .filter(t -> m.getId().equals(t.getMatchId()))
                    .toList();
            event.put("teams", linkedTeams.stream().map(t -> {
                Map<String, Object> td = new HashMap<>();
                td.put("id",     t.getId());
                td.put("name",   t.getName());
                td.put("status", t.getStatus());
                return td;
            }).toList());
            return event;
        }).toList();
    }

    public Map<String, Object> getTeamStatus(Long teamId) {
        Team team = getById(teamId);
        Map<String, Object> result = new HashMap<>();
        result.put("teamId",      team.getId());
        result.put("name",        team.getName());
        result.put("status",      team.getStatus());
        result.put("matchId",     team.getMatchId());
        long memberCount = memberRepo.countByTeamIdAndIsActiveTrue(teamId);
        result.put("memberCount", memberCount);
        result.put("maxMembers",  team.getMaxMembers());
        result.put("readyToStart", memberCount >= team.getMaxMembers());
        if (team.getMatchId() != null) {
            matchRepo.findById(team.getMatchId()).ifPresent(match -> {
                result.put("matchDate",   match.getMatchDate());
                result.put("matchStatus", match.getStatus());
            });
        }
        return result;
    }

    // =========================================================
    //  SCHEDULER — AUTOMATISATION COMPLÈTE
    //
    //  Cycle complet :
    //  SCHEDULED  → (matchDate atteinte)  → match passe à PLAYED
    //  ACTIVE     → (match PLAYED)        → équipe passe à IN_MATCH puis CLOSED
    //
    //  Toutes les 5 secondes.
    // =========================================================

    @Scheduled(fixedRate = 5_000)
    @Transactional
    public void processLifecycle() {
        LocalDateTime now = LocalDateTime.now();

        // ══════════════════════════════════════════════════════
        // ÉTAPE 1 — Démarrer automatiquement les matchs
        //
        // Condition : match.status == SCHEDULED ET matchDate <= now
        // Action    : match.status → PLAYED  (fin immédiate après 2 secondes)
        //             On met directement PLAYED car la durée est 2 secondes :
        //             matchDate = heure de début → on vérifie matchDate + 2s <= now
        // ══════════════════════════════════════════════════════
        List<Match> scheduledMatches = matchRepo.findByStatus(Match.MatchStatus.SCHEDULED);

        for (Match match : scheduledMatches) {
            if (match.getMatchDate() == null) continue;

            boolean matchShouldStart = match.getMatchDate().isBefore(now);

            if (matchShouldStart) {
                // Le match démarre automatiquement
                // Après 2 secondes (matchDate + 2s <= now), il se termine
                boolean matchShouldEnd = match.getMatchDate().plusSeconds(2).isBefore(now);

                if (matchShouldEnd) {
                    // Fin automatique du match → statut PLAYED
                    match.setStatus(Match.MatchStatus.PLAYED);

                    // Générer des scores automatiques si non définis
                    if (match.getHomeScore() == null) {
                        match.setHomeScore(generateScore());
                    }
                    if (match.getAwayScore() == null) {
                        match.setAwayScore(generateScore());
                    }

                    matchRepo.save(match);

                    System.out.println("[Scheduler] Match #" + match.getId()
                            + " terminé automatiquement. Score: "
                            + match.getHomeScore() + " - " + match.getAwayScore());
                }
                // Si matchDate passée mais pas encore +2s → match "en cours"
                // (on ne change pas le statut ici, le prochain cycle le finira)
            }
        }

        // ══════════════════════════════════════════════════════
        // ÉTAPE 2 — Passer les équipes ACTIVE → IN_MATCH
        //
        // Condition : équipe ACTIVE + match lié + matchDate atteinte
        // ══════════════════════════════════════════════════════
        for (Team team : repo.findByStatus(Team.TeamStatus.ACTIVE)) {
            if (team.getMatchId() == null) continue;

            matchRepo.findById(team.getMatchId()).ifPresent(match -> {
                if (match.getMatchDate() == null) return;

                boolean started = match.getMatchDate().isBefore(now);

                if (started && match.getStatus() == Match.MatchStatus.SCHEDULED) {
                    team.setStatus(Team.TeamStatus.IN_MATCH);
                    repo.save(team);
                    System.out.println("[Scheduler] Team #" + team.getId()
                            + " → IN_MATCH (match #" + match.getId() + " démarré)");
                }

                // Si le match est déjà PLAYED, passer directement à CLOSED
                if (match.getStatus() == Match.MatchStatus.PLAYED) {
                    closeTeam(team.getId(), match.getHomeScore(), match.getAwayScore());
                    System.out.println("[Scheduler] Team #" + team.getId()
                            + " → CLOSED (depuis ACTIVE, match PLAYED)");
                }
            });
        }

        // ══════════════════════════════════════════════════════
        // ÉTAPE 3 — Passer les équipes IN_MATCH → CLOSED
        //
        // Condition : équipe IN_MATCH + match lié + match.status == PLAYED
        // Action    : supprimer les membres + mettre à jour le ranking
        // ══════════════════════════════════════════════════════
        for (Team team : repo.findByStatus(Team.TeamStatus.IN_MATCH)) {
            if (team.getMatchId() == null) continue;

            matchRepo.findById(team.getMatchId()).ifPresent(match -> {
                if (match.getStatus() == Match.MatchStatus.PLAYED) {
                    closeTeam(team.getId(), match.getHomeScore(), match.getAwayScore());
                    System.out.println("[Scheduler] Team #" + team.getId()
                            + " → CLOSED (depuis IN_MATCH, match PLAYED)"
                            + " | Score: " + match.getHomeScore()
                            + " - " + match.getAwayScore());
                }
            });
        }
    }

    // =========================================================
    //  PRIVÉ — Générer un score aléatoire (0 à 5)
    // =========================================================

    private int generateScore() {
        return (int) (Math.random() * 6); // 0, 1, 2, 3, 4 ou 5
    }

    // =========================================================
    //  PRIVÉ — Mise à jour du classement
    // =========================================================

    private void updateRanking(Team team, Integer homeScore, Integer awayScore) {
        int season = LocalDate.now().getYear();

        TeamRanking ranking = rankingRepo
                .findByTeamIdAndSeason(team.getId(), season)
                .orElse(TeamRanking.builder()
                        .teamId(team.getId())
                        .season(season)
                        .points(0)
                        .position(0)
                        .matchesPlayed(0)
                        .wins(0)
                        .goalDifference(0)
                        .build());

        // Toujours incrémenter matchesPlayed
        ranking.setMatchesPlayed(ranking.getMatchesPlayed() + 1);

        if (homeScore != null && awayScore != null) {
            // On suppose que cette équipe est l'équipe "home"
            // Si vous avez homeTeamId et awayTeamId dans Match,
            // adaptez ici pour calculer le bon diff selon le côté de l'équipe
            int diff = homeScore - awayScore;
            ranking.setGoalDifference(ranking.getGoalDifference() + diff);

            if (diff > 0) {
                // Victoire → 3 points
                ranking.setWins(ranking.getWins() + 1);
                ranking.setPoints(ranking.getPoints() + 3);
            } else if (diff == 0) {
                // Nul → 1 point
                ranking.setPoints(ranking.getPoints() + 1);
            }
            // Défaite → 0 point (déjà géré par défaut)
        }

        rankingRepo.save(ranking);

        System.out.println("[Ranking] Team #" + team.getId()
                + " | Saison " + season
                + " | Points: " + ranking.getPoints()
                + " | Wins: " + ranking.getWins()
                + " | Matches: " + ranking.getMatchesPlayed());
    }
}