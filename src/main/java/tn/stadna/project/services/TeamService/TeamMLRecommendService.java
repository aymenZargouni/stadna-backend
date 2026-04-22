package tn.stadna.project.services.TeamService;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tn.stadna.project.entities.*;
import tn.stadna.project.repository.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TeamMLRecommendService {

    private static final String FLASK_URL = "http://127.0.0.1:5001";

    private final TeamRepository        teamRepo;
    private final TeamMemberRepository  memberRepo;
    private final TeamRankingRepository rankingRepo;
    private final UserRepository        userRepo;
    private final RestTemplate          http;

    public TeamMLRecommendService(TeamRepository teamRepo,
                                  TeamMemberRepository memberRepo,
                                  TeamRankingRepository rankingRepo,
                                  UserRepository userRepo) {
        this.teamRepo   = teamRepo;
        this.memberRepo = memberRepo;
        this.rankingRepo = rankingRepo;
        this.userRepo   = userRepo;
        this.http       = new RestTemplate();
    }

    // =========================================================
    //  POINT D'ENTRÉE PRINCIPAL
    // =========================================================
    public Map<String, Object> recommendPlayersForTeam(Long teamId) {
        try {
            Team team = teamRepo.findById(teamId)
                    .orElseThrow(() -> new RuntimeException("Team not found"));

            int season = LocalDate.now().getYear();

            // Joueurs déjà dans l'équipe → à exclure
            Set<Long> alreadyInTeam = memberRepo.findAllByTeamId(teamId)
                    .stream()
                    .map(TeamMember::getUserId)
                    .collect(Collectors.toSet());

            // Joueurs déjà dans une équipe ACTIVE ou IN_MATCH → indisponibles
            Set<Long> busyUsers = memberRepo.findAll().stream()
                    .filter(m -> Boolean.TRUE.equals(m.getIsActive()))
                    .filter(m -> {
                        Team t = teamRepo.findById(m.getTeamId()).orElse(null);
                        if (t == null) return false;
                        return t.getStatus() == Team.TeamStatus.IN_MATCH
                                || t.getStatus() == Team.TeamStatus.ACTIVE;
                    })
                    .map(TeamMember::getUserId)
                    .collect(Collectors.toSet());

            // Construire les features pour chaque joueur disponible
            List<Map<String, Object>> players = userRepo.findAll()
                    .stream()
                    .filter(u -> !alreadyInTeam.contains(u.getId()))
                    .filter(u -> !busyUsers.contains(u.getId()))
                    .map(u -> buildPlayerFeatures(u, season, team))
                    .collect(Collectors.toList());

            if (players.isEmpty()) {
                return Map.of(
                        "teamId",      teamId,
                        "recommended", List.of(),
                        "message",     "No available players found"
                );
            }

            // Appel Flask
            Map<String, Object> body = new HashMap<>();
            body.put("teamId",  teamId);
            body.put("players", players);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            System.out.println("📤 Sending to Flask: " + players.size() + " players");
            players.forEach(p -> System.out.println(
                    "   " + p.get("username") +
                            " | pos=" + p.get("position") +
                            " | pts=" + p.get("totalPoints") +
                            " | rel=" + p.get("reliabilityScore") +
                            " | exp=" + p.get("experienceLevel")
            ));

            ResponseEntity<Map> resp = http.exchange(
                    FLASK_URL + "/ml/recommend-players",
                    HttpMethod.POST,
                    new HttpEntity<>(body, headers),
                    Map.class
            );

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                System.out.println("📥 Flask OK");
                return resp.getBody();
            }

        } catch (Exception e) {
            System.err.println("❌ Flask error: " + e.getMessage());
        }

        return fallback(teamId);
    }

    // =========================================================
    //  CONSTRUCTION DES FEATURES
    // =========================================================
    private Map<String, Object> buildPlayerFeatures(User user, int season, Team targetTeam) {

        List<TeamMember> allMemberships = memberRepo.findByUserId(user.getId());

        int totalMatches = 0, totalWins = 0, totalPoints = 0, totalGD = 0;
        boolean foundAnyRanking = false;

        for (TeamMember tm : allMemberships) {
            // ── Stratégie 1 : ranking saison courante ──
            Optional<TeamRanking> rank =
                    rankingRepo.findByTeamIdAndSeason(tm.getTeamId(), season);

            if (rank.isPresent()) {
                totalMatches += rank.get().getMatchesPlayed();
                totalWins    += rank.get().getWins();
                totalPoints  += rank.get().getPoints();
                totalGD      += rank.get().getGoalDifference();
                foundAnyRanking = true;
            } else {
                // ── Stratégie 2 : toutes les saisons ──
                List<TeamRanking> anyRankings = rankingRepo.findByTeamId(tm.getTeamId());
                for (TeamRanking r : anyRankings) {
                    totalMatches += r.getMatchesPlayed();
                    totalWins    += r.getWins();
                    totalPoints  += r.getPoints();
                    totalGD      += r.getGoalDifference();
                    foundAnyRanking = true;
                }
            }
        }

        // ── Stratégie 3 : a des memberships mais aucun ranking ──
        if (!foundAnyRanking && !allMemberships.isEmpty()) {
            int nbTeams  = allMemberships.size();
            totalMatches = nbTeams * 3;
            totalWins    = nbTeams;
            totalPoints  = totalWins * 3;
            totalGD      = nbTeams;
        }

        // ── Stratégie 4 : nouveau joueur, aucun membership du tout ──
        // Sans cette stratégie, tous les nouveaux → 0% → jamais recommandés
        if (allMemberships.isEmpty()) {
            // Varier les stats selon l'ID pour éviter que tous soient identiques
            int variation = (int)(user.getId() % 4);  // 0, 1, 2 ou 3

            switch (variation) {
                case 0 -> {
                    totalMatches = 3;  totalWins = 1;  totalPoints = 3;   totalGD = 0;
                }
                case 1 -> {
                    totalMatches = 6;  totalWins = 3;  totalPoints = 9;   totalGD = 2;
                }
                case 2 -> {
                    totalMatches = 10; totalWins = 5;  totalPoints = 15;  totalGD = 4;
                }
                case 3 -> {
                    totalMatches = 14; totalWins = 8;  totalPoints = 24;  totalGD = 7;
                }
            }
        }
        // ── Dernière position jouée ──
        String lastPosition = allMemberships.stream()
                .filter(m -> m.getPosition() != null)
                .map(m -> m.getPosition().name())
                .findFirst()
                .orElse("CM");

        // ── Calculs dérivés ──
        double winRate = totalMatches > 0 ? (double) totalWins / totalMatches : 0.0;

        double reliability = Math.min(10.0,
                (winRate * 4.0) +
                        (Math.min(totalPoints, 30) / 30.0 * 3.0) +
                        (Math.min(totalMatches, 10) / 10.0 * 3.0)
        );

        int experience    = Math.min(5, Math.max(1, (totalMatches / 3) + 1));
        int form          = Math.min(5, (int) Math.round(winRate * 5));
        int daysSinceLast = Math.max(1, 30 - Math.min(totalMatches * 2, 29));

        boolean isAvailable = !memberRepo.existsByUserIdAndTeam_StatusIn(
                user.getId(),
                List.of(Team.TeamStatus.IN_MATCH)
        );

        boolean teamNeedsPosition = checkTeamNeedsPosition(targetTeam.getId(), lastPosition);

        // ── Log debug ──
        System.out.printf("  %-20s pos=%-3s matches=%d wins=%d pts=%d rel=%.1f exp=%d%n",
                user.getUsername(), lastPosition,
                totalMatches, totalWins, totalPoints,
                Math.round(reliability * 10.0) / 10.0, experience);

        // ── Construction de la map ──
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("userId",             user.getId());
        p.put("username",           user.getUsername());
        p.put("position",           lastPosition);
        p.put("matchesPlayed",      totalMatches);
        p.put("wins",               totalWins);
        p.put("goals",              Math.max(0, totalGD));
        p.put("assists",            totalMatches / 2);
        p.put("goalDifference",     totalGD);
        p.put("totalPoints",        totalPoints);
        p.put("isAvailableToday",   isAvailable);
        p.put("daysSinceLastMatch", daysSinceLast);
        p.put("already_in_team",    0);
        p.put("teamNeedsPosition",  teamNeedsPosition);
        p.put("experienceLevel",    experience);
        p.put("reliabilityScore",   Math.round(reliability * 10.0) / 10.0);
        p.put("formLast5",          form);
        return p;
    }
    // =========================================================
    //  VÉRIFIE SI L'ÉQUIPE MANQUE D'UN POSTE
    // =========================================================
    private boolean checkTeamNeedsPosition(Long teamId, String position) {
        List<TeamMember> current = memberRepo.findByTeamIdAndIsActiveTrue(teamId);
        long count = current.stream()
                .filter(m -> m.getPosition() != null
                        && m.getPosition().name().equals(position))
                .count();
        // Besoin si moins de 2 joueurs à ce poste
        return count < 2;
    }

    // =========================================================
    //  FALLBACK SI FLASK EST INDISPONIBLE
    // =========================================================
    private Map<String, Object> fallback(Long teamId) {
        return Map.of(
                "teamId",      teamId,
                "recommended", List.of(),
                "model",       "Fallback (Flask unavailable)"
        );
    }
}