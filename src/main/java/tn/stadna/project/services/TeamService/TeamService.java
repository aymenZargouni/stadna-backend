package tn.stadna.project.services.TeamService;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.*;
import tn.stadna.project.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TeamService {

    private static final long MATCH_DURATION_MINUTES = 5;
    private static final int  REQUIRED_MEMBERS       = 7;

    private final TeamRepository             repo;
    private final MatchRepository            matchRepo;
    private final TeamMemberRepository       memberRepo;
    private final TeamRankingRepository      rankingRepo;
    private final MatchParticipantRepository participantRepo;
    private final UserRepository             userRepo;

    public TeamService(TeamRepository repo,
                       MatchRepository matchRepo,
                       TeamMemberRepository memberRepo,
                       TeamRankingRepository rankingRepo,
                       MatchParticipantRepository participantRepo,
                       UserRepository userRepo) {
        this.repo            = repo;
        this.matchRepo       = matchRepo;
        this.memberRepo      = memberRepo;
        this.rankingRepo     = rankingRepo;
        this.participantRepo = participantRepo;
        this.userRepo        = userRepo;
    }

    // =========================================================
    //  CRUD ORIGINAL — INCHANGÉ
    // =========================================================

    public List<Team> getAll() { return repo.findAll(); }

    public Team getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Team not found"));
    }

    public Team create(Team team) {
        if (repo.findByName(team.getName()).isPresent())
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Team name already exists");
        if (team.getStatus() == null)
            team.setStatus(Team.TeamStatus.ACTIVE);
        if (team.getMaxMembers() == null || team.getMaxMembers() <= 0)
            team.setMaxMembers(REQUIRED_MEMBERS);
        return repo.save(team);
    }

    public Team update(Long id, Team payload) {
        Team existing = getById(id);
        existing.setName(payload.getName());
        existing.setCaptainId(payload.getCaptainId());
        if (payload.getLatitude() != null)  existing.setLatitude(payload.getLatitude());
        if (payload.getLongitude() != null) existing.setLongitude(payload.getLongitude());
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

        if (match.getStatus() != Match.MatchStatus.SCHEDULED)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This match is no longer available (status: " + match.getStatus() + ")");

        if (memberRepo.existsByUserIdAndTeam_StatusIn(captainId,
                List.of(Team.TeamStatus.ACTIVE, Team.TeamStatus.IN_MATCH)))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You are already in an active or ongoing team");

        if (repo.findByName(name).isPresent())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Team name already exists");

        Team team = Team.builder()
                .name(name).captainId(captainId)
                .matchId(matchId).status(Team.TeamStatus.ACTIVE)
                .maxMembers(REQUIRED_MEMBERS).build();
        team = repo.save(team);

        memberRepo.save(TeamMember.builder()
                .teamId(team.getId()).userId(captainId)
                .position(Position.GK).isActive(true).build());

        return team;
    }

    public TeamMember addMember(Long teamId, Long userId, Position position) {
        Team team = getById(teamId);

        if (team.getStatus() == Team.TeamStatus.IN_MATCH)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Team is currently in a match");
        if (team.getStatus() == Team.TeamStatus.CLOSED)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Team is closed");

        long count = memberRepo.countByTeamIdAndIsActiveTrue(teamId);
        if (count >= team.getMaxMembers())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Team is full (" + REQUIRED_MEMBERS + "/" + REQUIRED_MEMBERS + ")");

        // ── Vérifier si le joueur est DÉJÀ dans cette équipe (actif ou pending) ──
        // C'est la cause du 400 "bad request"
        boolean alreadyInThisTeam = memberRepo.existsByUserIdAndTeamId(userId, teamId);
        if (alreadyInThisTeam)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This player is already a member (or has a pending request) in this team");

        // ── Vérifier si déjà dans une autre équipe ACTIVE / IN_MATCH ──
        if (memberRepo.existsByUserIdAndTeam_StatusIn(userId,
                List.of(Team.TeamStatus.ACTIVE, Team.TeamStatus.IN_MATCH)))
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This player is already in an active or ongoing team");

        // ── Vérification disponibilité temporelle ──
        if (team.getMatchId() != null) {
            matchRepo.findById(team.getMatchId()).ifPresent(targetMatch -> {
                if (targetMatch.getMatchDate() == null) return;
                LocalDate matchDay = targetMatch.getMatchDate().toLocalDate();

                boolean conflict = memberRepo.findByUserId(userId).stream()
                        .filter(m -> Boolean.TRUE.equals(m.getIsActive()))
                        .anyMatch(m -> {
                            if (m.getTeamId() == null) return false;
                            Team t = repo.findById(m.getTeamId()).orElse(null);
                            if (t == null || t.getMatchId() == null) return false;
                            Match mx = matchRepo.findById(t.getMatchId()).orElse(null);
                            if (mx == null || mx.getMatchDate() == null) return false;
                            return mx.getMatchDate().toLocalDate().equals(matchDay);
                        });

                if (conflict)
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Player already has a match on " + matchDay);
            });
        }

        return memberRepo.save(TeamMember.builder()
                .teamId(teamId).userId(userId)
                .position(position).isActive(true).build());
    }

    public List<TeamMember> getMembers(Long teamId) {
        getById(teamId);
        return memberRepo.findByTeamIdAndIsActiveTrue(teamId);
    }

    // =========================================================
    //  AVAILABLE PLAYERS — CORRIGÉ
    //
    //  PROBLÈME : les membres déjà dans l'équipe apparaissaient
    //  CAUSE    : alreadyInTeam utilisait findByTeamIdAndIsActiveTrue
    //             mais les members pending (isActive=false) n'étaient pas exclus
    //
    //  CORRECTION : exclure TOUS les userId de cette équipe (actifs ET pending)
    //               + exclure les userId déjà dans TOUTE équipe active
    // =========================================================

    public List<Map<String, Object>> getAvailablePlayersForTeam(Long teamId) {
        Team team = getById(teamId);

        // ── 1. UserIds DÉJÀ dans cette équipe (actifs + pending) ──────────
        Set<Long> alreadyInTeam = memberRepo.findAllByTeamId(teamId)
                .stream().map(TeamMember::getUserId)
                .collect(Collectors.toSet());

        // ── 2. UserIds déjà dans UNE AUTRE équipe ACTIVE / IN_MATCH ───────
        Set<Long> busyInOtherTeam = new HashSet<>();
        try {
            busyInOtherTeam = memberRepo.findAll().stream()
                    .filter(m -> Boolean.TRUE.equals(m.getIsActive()))
                    .filter(m -> !m.getTeamId().equals(teamId)) // pas cette équipe
                    .filter(m -> {
                        Team t = repo.findById(m.getTeamId()).orElse(null);
                        if (t == null) return false;
                        return t.getStatus() == Team.TeamStatus.ACTIVE
                                || t.getStatus() == Team.TeamStatus.IN_MATCH;
                    })
                    .map(TeamMember::getUserId)
                    .collect(Collectors.toSet());
        } catch (Exception ignored) {}

        // ── 3. UserIds occupés ce jour (conflit de date de match) ──────────
        Set<Long> busyOnMatchDay = new HashSet<>();
        if (team.getMatchId() != null) {
            Match targetMatch = matchRepo.findById(team.getMatchId()).orElse(null);
            if (targetMatch != null && targetMatch.getMatchDate() != null) {
                LocalDate matchDay = targetMatch.getMatchDate().toLocalDate();

                busyOnMatchDay = memberRepo.findAll().stream()
                        .filter(m -> Boolean.TRUE.equals(m.getIsActive()))
                        .filter(m -> !m.getTeamId().equals(teamId))
                        .filter(m -> {
                            Team t = repo.findById(m.getTeamId()).orElse(null);
                            if (t == null || t.getMatchId() == null) return false;
                            Match mx = matchRepo.findById(t.getMatchId()).orElse(null);
                            if (mx == null || mx.getMatchDate() == null) return false;
                            return mx.getMatchDate().toLocalDate().equals(matchDay);
                        })
                        .map(TeamMember::getUserId)
                        .collect(Collectors.toSet());
            }
        }

        final Set<Long> finalBusyOther = busyInOtherTeam;
        final Set<Long> finalBusyDay   = busyOnMatchDay;

        // ── 4. Retourner tous les users disponibles ─────────────────────────
        return userRepo.findAll().stream()
                .filter(u -> !alreadyInTeam.contains(u.getId()))     // pas dans cette équipe
                .filter(u -> !finalBusyOther.contains(u.getId()))    // pas dans autre équipe active
                .filter(u -> !finalBusyDay.contains(u.getId()))      // pas de conflit de date
                .map(u -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("userId",   u.getId());
                    map.put("username", u.getUsername());
                    map.put("avatar",
                            "https://api.dicebear.com/7.x/avataaars/svg?seed="
                                    + u.getUsername());
                    return map;
                })
                .collect(Collectors.toList());
    }

    public Team startMatch(Long teamId) {
        Team team = getById(teamId);
        if (team.getStatus() != Team.TeamStatus.ACTIVE
                && team.getStatus() != Team.TeamStatus.BUILDING)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Team is not in recruitable state");
        if (team.getMatchId() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No match linked");
        long members = memberRepo.countByTeamIdAndIsActiveTrue(teamId);
        if (members < REQUIRED_MEMBERS)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Need " + REQUIRED_MEMBERS + " members. Current: " + members);
        team.setStatus(Team.TeamStatus.IN_MATCH);
        return repo.save(team);
    }

    @Transactional
    public Team closeTeam(Long teamId, Integer homeScore, Integer awayScore) {
        Team team = getById(teamId);
        if (team.getStatus() == Team.TeamStatus.CLOSED)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Team is already closed");

        updateRankingWithMatch(team, homeScore, awayScore, team.getMatchId());
        memberRepo.deleteAllByTeamId(teamId);
        team.setStatus(Team.TeamStatus.BUILDING);
        team.setMatchId(null);
        return repo.save(team);
    }

    public Team linkMatch(Long teamId, Long matchId) {
        Team team = getById(teamId);
        if (team.getStatus() == Team.TeamStatus.CLOSED)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Team is closed");
        Match match = matchRepo.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Match not found"));
        if (match.getStatus() != Match.MatchStatus.SCHEDULED)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Match not available: " + match.getStatus());
        team.setMatchId(matchId);
        if (team.getStatus() == Team.TeamStatus.BUILDING)
            team.setStatus(Team.TeamStatus.ACTIVE);
        return repo.save(team);
    }

    // =========================================================
    //  SCHEDULER — AUTOMATIQUE
    // =========================================================

    @Scheduled(fixedRate = 10_000)
    @Transactional
    public void processLifecycle() {
        LocalDateTime now = LocalDateTime.now();

        List<Team> recruitable = new ArrayList<>();
        recruitable.addAll(repo.findByStatus(Team.TeamStatus.ACTIVE));
        recruitable.addAll(repo.findByStatus(Team.TeamStatus.BUILDING));

        for (Team team : recruitable) {
            if (team.getMatchId() == null) continue;
            matchRepo.findById(team.getMatchId()).ifPresent(match -> {
                if (match.getMatchDate() == null) return;
                if (!match.getMatchDate().isBefore(now)) return;
                if (match.getStatus() != Match.MatchStatus.SCHEDULED) return;

                long members = memberRepo.countByTeamIdAndIsActiveTrue(team.getId());
                if (members >= REQUIRED_MEMBERS) {
                    team.setStatus(Team.TeamStatus.IN_MATCH);
                    repo.save(team);
                    log("✅ Team #" + team.getId() + " [" + team.getName() + "] → IN_MATCH");
                } else {
                    log("⚠️ Team #" + team.getId() + " BLOCKED — "
                            + members + "/" + REQUIRED_MEMBERS + " members");
                }
            });
        }

        for (Match match : matchRepo.findByStatus(Match.MatchStatus.SCHEDULED)) {
            if (match.getMatchDate() == null) continue;
            if (match.getMatchDate().plusMinutes(MATCH_DURATION_MINUTES).isBefore(now)) {
                if (match.getHomeScore() == null) match.setHomeScore(randomScore());
                if (match.getAwayScore() == null) match.setAwayScore(randomScore());
                match.setStatus(Match.MatchStatus.PLAYED);
                matchRepo.save(match);
                log("⚽ Match #" + match.getId() + " → PLAYED | "
                        + match.getHomeScore() + "-" + match.getAwayScore());
            }
        }

        for (Team team : repo.findByStatus(Team.TeamStatus.IN_MATCH)) {
            if (team.getMatchId() == null) continue;
            matchRepo.findById(team.getMatchId()).ifPresent(match -> {
                if (match.getStatus() == Match.MatchStatus.PLAYED)
                    doPostMatchReset(team, match);
            });
        }

        for (Team team : repo.findByStatus(Team.TeamStatus.ACTIVE)) {
            if (team.getMatchId() == null) continue;
            matchRepo.findById(team.getMatchId()).ifPresent(match -> {
                if (match.getStatus() == Match.MatchStatus.PLAYED)
                    doPostMatchReset(team, match);
            });
        }
    }

    @Transactional
    void doPostMatchReset(Team team, Match match) {
        if (team.getStatus() == Team.TeamStatus.BUILDING) return;

        saveParticipationHistory(team, match);
        updateRankingWithMatch(team, match.getHomeScore(), match.getAwayScore(), match.getId());
        memberRepo.deleteAllByTeamId(team.getId());
        team.setStatus(Team.TeamStatus.BUILDING);
        team.setMatchId(null);
        repo.save(team);

        log("🔨 Team #" + team.getId() + " [" + team.getName()
                + "] → BUILDING | " + match.getHomeScore()
                + "-" + match.getAwayScore());
    }

    private void saveParticipationHistory(Team team, Match match) {
        List<TeamMember> members = memberRepo.findByTeamIdAndIsActiveTrue(team.getId());
        if (members.isEmpty()) return;

        for (TeamMember tm : members) {
            if (participantRepo.existsByMatchIdAndUserId(
                    match.getId(), tm.getUserId())) continue;

            User user = userRepo.findById(tm.getUserId()).orElse(null);
            if (user == null) continue;

            MatchParticipant participant = new MatchParticipant();
            participant.setMatch(match);
            participant.setUser(user);
            participant.setTeamId(team.getId());
            participantRepo.save(participant);
        }
        log("📋 Historique — " + members.size()
                + " joueurs sauvegardés pour [" + team.getName() + "]");
    }

    // =========================================================
    //  GEO
    // =========================================================

    public List<Map<String, Object>> getNearbyTeams(
            double lat, double lng, double radiusKm) {
        return repo.findNearby(lat, lng, radiusKm).stream()
                .filter(t -> t.getStatus() == Team.TeamStatus.ACTIVE
                        || t.getStatus() == Team.TeamStatus.BUILDING)
                .map(t -> {
                    long memberCount = memberRepo.countByTeamIdAndIsActiveTrue(t.getId());
                    if (memberCount >= REQUIRED_MEMBERS) return null;

                    double distance = haversine(lat, lng, t.getLatitude(), t.getLongitude());
                    Map<String, Object> m = new HashMap<>();
                    m.put("id",          t.getId());
                    m.put("name",        t.getName());
                    m.put("status",      t.getStatus());
                    m.put("captainId",   t.getCaptainId());
                    m.put("captain",     t.getCaptain());
                    m.put("matchId",     t.getMatchId());
                    m.put("latitude",    t.getLatitude());
                    m.put("longitude",   t.getLongitude());
                    m.put("memberCount", memberCount);
                    m.put("spotsLeft",   REQUIRED_MEMBERS - memberCount);
                    m.put("distanceKm",  Math.round(distance * 10.0) / 10.0);

                    if (t.getMatchId() != null) {
                        matchRepo.findById(t.getMatchId()).ifPresent(mx -> {
                            m.put("matchDate",   mx.getMatchDate());
                            m.put("matchStatus", mx.getStatus());
                        });
                    }
                    return m;
                })
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingDouble(
                        m -> ((Number) m.get("distanceKm")).doubleValue()))
                .collect(Collectors.toList());
    }

    private double haversine(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    // =========================================================
    //  EXPLORE
    // =========================================================

    public List<Map<String, Object>> getExploreTeams() {
        return repo.findAll().stream()
                .filter(t -> t.getStatus() != Team.TeamStatus.IN_MATCH
                        && t.getStatus() != Team.TeamStatus.CLOSED)
                .map(t -> {
                    long memberCount = memberRepo.countByTeamIdAndIsActiveTrue(t.getId());
                    if (memberCount >= REQUIRED_MEMBERS) return null;

                    Map<String, Object> info = new HashMap<>();
                    info.put("id",          t.getId());
                    info.put("name",        t.getName());
                    info.put("status",      t.getStatus());
                    info.put("captainId",   t.getCaptainId());
                    info.put("captain",     t.getCaptain());
                    info.put("matchId",     t.getMatchId());
                    info.put("latitude",    t.getLatitude());
                    info.put("longitude",   t.getLongitude());
                    info.put("memberCount", memberCount);
                    info.put("spotsLeft",   REQUIRED_MEMBERS - memberCount);
                    info.put("isReady",     memberCount == REQUIRED_MEMBERS);

                    if (t.getMatchId() != null) {
                        matchRepo.findById(t.getMatchId()).ifPresent(m -> {
                            info.put("matchDate",   m.getMatchDate());
                            info.put("matchStatus", m.getStatus());
                        });
                    }
                    return info;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    // =========================================================
    //  SMART CALENDAR
    // =========================================================

    public List<Map<String, Object>> getCalendarEvents() {
        LocalDateTime now = LocalDateTime.now();
        return matchRepo.findAll().stream().map(m -> {
            Map<String, Object> event = new HashMap<>();
            event.put("matchId",      m.getId());
            event.put("matchDate",    m.getMatchDate());
            event.put("matchEndTime", m.getMatchDate() != null
                    ? m.getMatchDate().plusMinutes(MATCH_DURATION_MINUTES) : null);
            event.put("status",    m.getStatus());
            event.put("homeScore", m.getHomeScore());
            event.put("awayScore", m.getAwayScore());

            List<Team> linked = repo.findAll().stream()
                    .filter(t -> m.getId().equals(t.getMatchId())).toList();

            List<Map<String, Object>> teamsInfo = linked.stream().map(t -> {
                long cnt = memberRepo.countByTeamIdAndIsActiveTrue(t.getId());
                Map<String, Object> td = new HashMap<>();
                td.put("id",             t.getId());
                td.put("name",           t.getName());
                td.put("status",         t.getStatus());
                td.put("memberCount",    cnt);
                td.put("spotsLeft",      REQUIRED_MEMBERS - cnt);
                td.put("isReady",        cnt >= REQUIRED_MEMBERS);
                td.put("readinessScore", computeReadinessScore(t, cnt));
                return td;
            }).toList();

            event.put("teams", teamsInfo);

            String label;
            if (m.getStatus() == Match.MatchStatus.PLAYED)
                label = "Terminé (" + m.getHomeScore() + "-" + m.getAwayScore() + ")";
            else if (m.getMatchDate() != null && m.getMatchDate().isBefore(now))
                label = "En cours";
            else label = "Programmé";
            event.put("label", label);

            long readyCount = teamsInfo.stream()
                    .filter(t -> Boolean.TRUE.equals(t.get("isReady"))).count();
            event.put("readyTeamsCount",  readyCount);
            event.put("matchOpportunity", readyCount >= 2);

            if (readyCount == 1) {
                teamsInfo.stream()
                        .filter(t -> !Boolean.TRUE.equals(t.get("isReady")))
                        .findFirst().ifPresent(incomplete ->
                                event.put("suggestion",
                                        "Team '" + incomplete.get("name")
                                                + "' needs " + incomplete.get("spotsLeft")
                                                + " more player(s) to enable this match"));
            }
            return event;
        }).toList();
    }

    // =========================================================
    //  SMART CALENDAR — MÉTHODE CORRIGÉE
    //  Remplacer l'ancienne getWeeklyCalendar() par celle-ci
    // =========================================================

    public Map<String, Object> getWeeklyCalendar() {
        LocalDateTime now     = LocalDateTime.now();
        LocalDateTime weekEnd = now.plusDays(7);

        // ── Matchs des 7 prochains jours ────────────────────────────
        List<Match> upcoming = matchRepo.findAll().stream()
                .filter(m -> m.getMatchDate() != null
                        && m.getMatchDate().isAfter(now)
                        && m.getMatchDate().isBefore(weekEnd))
                .sorted(Comparator.comparing(Match::getMatchDate))
                .toList();

        // ── Grouper par jour ─────────────────────────────────────────
        Map<LocalDate, List<Map<String, Object>>> byDay = new LinkedHashMap<>();

        for (Match m : upcoming) {
            LocalDate day = m.getMatchDate().toLocalDate();
            byDay.computeIfAbsent(day, k -> new ArrayList<>());

            List<Team> linked = repo.findAll().stream()
                    .filter(t -> m.getId().equals(t.getMatchId())).toList();

            Map<String, Object> event = new HashMap<>();
            event.put("matchId",   m.getId());
            event.put("matchDate", m.getMatchDate());
            event.put("status",    m.getStatus());

            List<Map<String, Object>> teamsInfo = linked.stream().map(t -> {
                long cnt = memberRepo.countByTeamIdAndIsActiveTrue(t.getId());
                Map<String, Object> td = new HashMap<>();
                td.put("id",             t.getId());
                td.put("name",           t.getName());
                td.put("memberCount",    cnt);
                td.put("spotsLeft",      REQUIRED_MEMBERS - cnt);
                td.put("isReady",        cnt >= REQUIRED_MEMBERS);
                td.put("readiness",      cnt + "/" + REQUIRED_MEMBERS);
                td.put("readinessScore", computeReadinessScore(t, cnt));
                return td;
            }).toList();

            event.put("teams", teamsInfo);

            long readyCount = teamsInfo.stream()
                    .filter(t -> Boolean.TRUE.equals(t.get("isReady"))).count();
            event.put("allReady",         readyCount == linked.size() && !linked.isEmpty());
            event.put("matchOpportunity", readyCount >= 2);
            byDay.get(day).add(event);
        }

        Map<String, Integer> heatmap = new LinkedHashMap<>();

        // Nombre total d'utilisateurs enregistrés dans le système
        long totalUsers = userRepo.findAll().size();

        for (int i = 0; i < 7; i++) {
            LocalDate day = now.toLocalDate().plusDays(i);

            // Users occupés CE jour = membres actifs d'une équipe
            // dont le match est prévu CE jour précis
            long busyOnDay = memberRepo.findAll().stream()
                    .filter(m -> Boolean.TRUE.equals(m.getIsActive()))
                    .filter(m -> m.getTeamId() != null)
                    .filter(m -> {
                        // Équipe du membre
                        Team t = repo.findById(m.getTeamId()).orElse(null);
                        if (t == null || t.getMatchId() == null) return false;

                        // Match lié à l'équipe
                        Match mx = matchRepo.findById(t.getMatchId()).orElse(null);
                        if (mx == null || mx.getMatchDate() == null) return false;

                        // Le match est-il CE jour ?
                        boolean sameDay = mx.getMatchDate().toLocalDate().equals(day);

                        // Le match est-il encore à venir ou en cours ?
                        boolean relevant = mx.getStatus() == Match.MatchStatus.SCHEDULED
                                || mx.getStatus() == Match.MatchStatus.PLAYED;

                        return sameDay && relevant;
                    })
                    .map(TeamMember::getUserId)
                    .distinct()
                    .count();

            // Joueurs libres ce jour = total - occupés
            int freeCount = (int)(totalUsers - busyOnDay);
            heatmap.put(day.toString(), Math.max(0, freeCount));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("byDay", byDay.entrySet().stream().map(e -> {
            Map<String, Object> d = new HashMap<>();
            d.put("date",   e.getKey().toString());
            d.put("events", e.getValue());
            return d;
        }).toList());
        result.put("heatmap",       heatmap);
        result.put("totalUpcoming", upcoming.size());
        result.put("totalUsers",    totalUsers); // info utile pour le frontend
        return result;
    }

    // =========================================================
    //  DASHBOARD
    // =========================================================

    public Map<String, Object> getDashboard() {
        List<Team> all = repo.findAll();
        int season     = LocalDate.now().getYear();

        long totalTeams    = all.size();
        long activeTeams   = all.stream().filter(t -> t.getStatus() == Team.TeamStatus.ACTIVE).count();
        long buildingTeams = all.stream().filter(t -> t.getStatus() == Team.TeamStatus.BUILDING).count();
        long inMatchTeams  = all.stream().filter(t -> t.getStatus() == Team.TeamStatus.IN_MATCH).count();
        long closedTeams   = all.stream().filter(t -> t.getStatus() == Team.TeamStatus.CLOSED).count();
        long readyTeams    = all.stream()
                .filter(t -> t.getStatus() == Team.TeamStatus.ACTIVE
                        || t.getStatus() == Team.TeamStatus.BUILDING)
                .filter(t -> memberRepo.countByTeamIdAndIsActiveTrue(t.getId()) >= REQUIRED_MEMBERS)
                .count();

        long matchesPlayed    = matchRepo.findByStatus(Match.MatchStatus.PLAYED).size();
        long matchesScheduled = matchRepo.findByStatus(Match.MatchStatus.SCHEDULED).size();

        List<TeamRanking> top5 = rankingRepo.findAllByOrderByPointsDesc()
                .stream().filter(r -> r.getSeason() == season).limit(5).toList();

        LocalDateTime now  = LocalDateTime.now();
        long upcoming7days = matchRepo.findAll().stream()
                .filter(m -> m.getMatchDate() != null
                        && m.getMatchDate().isAfter(now)
                        && m.getMatchDate().isBefore(now.plusDays(7))
                        && m.getStatus() == Match.MatchStatus.SCHEDULED)
                .count();

        long availablePlayers = memberRepo.findAll().stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsActive()))
                .map(TeamMember::getUserId).distinct().count();

        Map<String, Object> dash = new HashMap<>();
        dash.put("totalTeams",       totalTeams);
        dash.put("activeTeams",      activeTeams);
        dash.put("buildingTeams",    buildingTeams);
        dash.put("inMatchTeams",     inMatchTeams);
        dash.put("closedTeams",      closedTeams);
        dash.put("readyTeams",       readyTeams);
        dash.put("matchesPlayed",    matchesPlayed);
        dash.put("matchesScheduled", matchesScheduled);
        dash.put("availablePlayers", availablePlayers);
        dash.put("upcomingMatches",  upcoming7days);
        dash.put("topRankings",      top5);
        dash.put("suggestions",      buildSuggestions(all));
        return dash;
    }

    private List<Map<String, Object>> buildSuggestions(List<Team> all) {
        List<Map<String, Object>> suggestions = new ArrayList<>();
        for (Team t : all) {
            if (t.getStatus() == Team.TeamStatus.CLOSED) continue;
            long cnt     = memberRepo.countByTeamIdAndIsActiveTrue(t.getId());
            long missing = REQUIRED_MEMBERS - cnt;
            if (missing > 0 && missing <= 3) {
                suggestions.add(Map.of(
                        "type",     "TEAM_COMPLETION",
                        "teamId",   t.getId(),
                        "teamName", t.getName(),
                        "missing",  missing,
                        "message",  "Team '" + t.getName() + "' needs " + missing + " more player(s)"
                ));
            }
        }
        List<Team> readyNoMatch = all.stream()
                .filter(t -> t.getStatus() == Team.TeamStatus.ACTIVE
                        || t.getStatus() == Team.TeamStatus.BUILDING)
                .filter(t -> t.getMatchId() == null)
                .filter(t -> memberRepo.countByTeamIdAndIsActiveTrue(t.getId()) >= REQUIRED_MEMBERS)
                .toList();
        if (readyNoMatch.size() >= 2) {
            suggestions.add(Map.of(
                    "type",    "MATCH_OPPORTUNITY",
                    "message", readyNoMatch.size() + " team(s) ready with no match — schedule one!",
                    "teams",   readyNoMatch.stream()
                            .map(t -> Map.of("id", t.getId(), "name", t.getName())).toList()
            ));
        }
        return suggestions;
    }

    // =========================================================
    //  STATUT DÉTAILLÉ
    // =========================================================

    public Map<String, Object> getTeamStatus(Long teamId) {
        Team team        = getById(teamId);
        long memberCount = memberRepo.countByTeamIdAndIsActiveTrue(teamId);

        Map<String, Object> result = new HashMap<>();
        result.put("teamId",         team.getId());
        result.put("name",           team.getName());
        result.put("status",         team.getStatus());
        result.put("matchId",        team.getMatchId());
        result.put("memberCount",    memberCount);
        result.put("maxMembers",     team.getMaxMembers());
        result.put("spotsLeft",      REQUIRED_MEMBERS - memberCount);
        result.put("isReady",        memberCount >= REQUIRED_MEMBERS);
        result.put("readinessScore", computeReadinessScore(team, memberCount));

        if (team.getMatchId() != null) {
            matchRepo.findById(team.getMatchId()).ifPresent(m -> {
                result.put("matchDate",    m.getMatchDate());
                result.put("matchEndTime", m.getMatchDate() != null
                        ? m.getMatchDate().plusMinutes(MATCH_DURATION_MINUTES) : null);
                result.put("matchStatus",  m.getStatus());
            });
        }
        return result;
    }

    public List<Team>        getByStatus(Team.TeamStatus s) { return repo.findByStatus(s); }
    public List<TeamRanking> getRankings()                  { return rankingRepo.findAllByOrderByPointsDesc(); }
    public List<Match>       getScheduledMatches()          { return matchRepo.findByStatus(Match.MatchStatus.SCHEDULED); }

    // =========================================================
    //  RANKING AUTO
    // =========================================================

    private void updateRankingWithMatch(Team team, Integer homeScore,
                                        Integer awayScore, Long matchId) {
        int season = LocalDate.now().getYear();
        TeamRanking ranking = rankingRepo
                .findByTeamIdAndSeason(team.getId(), season)
                .orElse(TeamRanking.builder()
                        .teamId(team.getId()).season(season)
                        .points(0).position(0).matchesPlayed(0)
                        .wins(0).goalDifference(0).build());

        ranking.setMatchesPlayed(ranking.getMatchesPlayed() + 1);

        if (homeScore != null && awayScore != null) {
            boolean isHome = true;
            if (matchId != null) {
                Match m = matchRepo.findById(matchId).orElse(null);
                if (m != null && m.getAwayTeamId() != null
                        && m.getAwayTeamId().equals(team.getId()))
                    isHome = false;
            }
            int goalsFor     = isHome ? homeScore : awayScore;
            int goalsAgainst = isHome ? awayScore : homeScore;
            int diff         = goalsFor - goalsAgainst;

            ranking.setGoalDifference(ranking.getGoalDifference() + diff);
            if (diff > 0) {
                ranking.setWins(ranking.getWins() + 1);
                ranking.setPoints(ranking.getPoints() + 3);
            } else if (diff == 0) {
                ranking.setPoints(ranking.getPoints() + 1);
            }
        }
        rankingRepo.save(ranking);
        log("📊 Ranking #" + team.getId() + " | Pts:" + ranking.getPoints()
                + " W:" + ranking.getWins() + " GD:" + ranking.getGoalDifference());
    }

    private int computeReadinessScore(Team team, long memberCount) {
        int score = (int)((memberCount * 100) / REQUIRED_MEMBERS);
        if (team.getMatchId() != null) score = Math.min(100, score + 5);
        return score;
    }

    // =========================================================
    //  HISTORIQUE
    // =========================================================

    public List<Map<String, Object>> getTeamHistory(Long teamId) {
        List<MatchParticipant> participations =
                participantRepo.findByTeamIdOrderByIdDesc(teamId);

        Map<Long, List<MatchParticipant>> byMatch = participations.stream()
                .collect(Collectors.groupingBy(p -> p.getMatch().getId()));

        return byMatch.entrySet().stream().map(entry -> {
                    Match match = entry.getValue().get(0).getMatch();
                    Map<String, Object> history = new HashMap<>();
                    history.put("matchDate", match.getMatchDate());
                    history.put("homeScore", match.getHomeScore());
                    history.put("awayScore", match.getAwayScore());

                    List<Map<String, Object>> members = entry.getValue().stream()
                            .map(p -> {
                                Map<String, Object> m = new HashMap<>();
                                m.put("username", p.getUser().getUsername());
                                m.put("avatar",
                                        "https://api.dicebear.com/7.x/avataaars/svg?seed="
                                                + p.getUser().getUsername());
                                return m;
                            })
                            .collect(Collectors.toList());

                    history.put("members", members);
                    return history;
                })
                .sorted(Comparator.comparing(
                        m -> m.get("matchDate") != null ? m.get("matchDate").toString() : "",
                        Comparator.reverseOrder()))
                .collect(Collectors.toList());
    }

    private int    randomScore() { return (int)(Math.random() * 6); }
    private void   log(String msg) {
        System.out.println("[TeamLifecycle] " + LocalDateTime.now() + " — " + msg);
    }
}