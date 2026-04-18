package tn.stadna.project.services.TeamService;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.Team;
import tn.stadna.project.entities.TeamRanking;
import tn.stadna.project.repository.TeamMemberRepository;
import tn.stadna.project.repository.TeamRankingRepository;
import tn.stadna.project.repository.TeamRepository;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TeamExternalService {

    private final TeamRepository        teamRepo;
    private final TeamMemberRepository  memberRepo;
    private final TeamRankingRepository rankingRepo;
    private final RestTemplate          http;
    private final ObjectMapper          mapper;

    public TeamExternalService(TeamRepository teamRepo,
                               TeamMemberRepository memberRepo,
                               TeamRankingRepository rankingRepo) {
        this.teamRepo    = teamRepo;
        this.memberRepo  = memberRepo;
        this.rankingRepo = rankingRepo;
        this.http        = new RestTemplate();
        this.mapper      = new ObjectMapper();
    }

    // =========================================================
    //  1. LOGO — DiceBear (URL construite localement, 0 appel réseau)
    // =========================================================

    public Map<String, Object> getTeamLogo(Long teamId) {
        Team t = require(teamId);
        String logoUrl = "https://api.dicebear.com/7.x/identicon/svg"
                + "?seed="            + enc(t.getName())
                + "&backgroundColor=0f172a"
                + "&backgroundType=solid"
                + "&size=128";

        return ordered(
                "teamId",   t.getId(),
                "teamName", t.getName(),
                "logoUrl",  logoUrl
        );
    }

    // =========================================================
    //  2. MOTIVATION — ZenQuotes (GET, sans clé)
    // =========================================================

    public Map<String, Object> getTeamMotivation(Long teamId) {
        Team t   = require(teamId);
        String q = "The strength of the team is each individual member.";
        String a = "Phil Jackson";

        try {
            ResponseEntity<String> resp = http.exchange(
                    "https://zenquotes.io/api/random",
                    HttpMethod.GET,
                    new HttpEntity<>(baseHeaders()),
                    String.class
            );

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                List<?> list = mapper.readValue(resp.getBody(), List.class);
                if (!list.isEmpty()) {
                    Object itemObj = list.get(0);
                    if (itemObj instanceof Map<?, ?> item) {
                        Object qObj = item.get("q");
                        Object aObj = item.get("a");
                        String rawQ = qObj != null ? String.valueOf(qObj) : "";
                        String rawA = aObj != null ? String.valueOf(aObj) : "";
                        if (rawQ.length() > 10 && !rawQ.toLowerCase().contains("too many")) {
                            q = rawQ;
                            a = rawA;
                        }
                    }
                }
            }
        } catch (Exception ex) {
            log("Motivation fallback: " + ex.getMessage());
        }

        return ordered(
                "teamId", t.getId(),
                "team",   t.getName(),
                "quote",  q,
                "author", a
        );
    }

    // =========================================================
    //  3. AI DESCRIPTION — HuggingFace gpt2 (POST, sans clé)
    // =========================================================

    public Map<String, Object> generateTeamDescription(Long teamId) {
        Team t = require(teamId);

        long memberCount = memberRepo.countByTeamIdAndIsActiveTrue(teamId);
        int  season      = LocalDate.now().getYear();

        Optional<TeamRanking> rank = rankingRepo.findByTeamIdAndSeason(teamId, season);
        int pts    = rank.map(TeamRanking::getPoints).orElse(0);
        int wins   = rank.map(TeamRanking::getWins).orElse(0);
        int played = rank.map(TeamRanking::getMatchesPlayed).orElse(0);
        int gd     = rank.map(TeamRanking::getGoalDifference).orElse(0);

        // Description intelligente par défaut (fallback)
        String desc = smartDesc(t.getName(), memberCount, pts, wins, played, gd);

        try {
            String prompt = String.format(
                    "Football team \"%s\": %d/7 players, %d pts, %d wins, " +
                            "%d matches, GD %+d. Give 2 exciting sentences:",
                    t.getName(), memberCount, pts, wins, played, gd);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("inputs", prompt);
            body.put("parameters", Map.of(
                    "max_new_tokens",   60,
                    "temperature",      0.85,
                    "return_full_text", false
            ));

            HttpHeaders headers = baseHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            ResponseEntity<String> resp = http.exchange(
                    "https://api-inference.huggingface.co/models/gpt2",
                    HttpMethod.POST,
                    new HttpEntity<>(mapper.writeValueAsString(body), headers),
                    String.class
            );

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                List<?> list = mapper.readValue(resp.getBody(), List.class);
                if (!list.isEmpty()) {
                    // ✅ FIX : utiliser .get() au lieu de .getOrDefault() sur Map<?,?>
                    Object itemObj = list.get(0);
                    if (itemObj instanceof Map<?, ?> item) {
                        Object genObj = item.get("generated_text");
                        String gen = genObj != null ? String.valueOf(genObj).trim() : "";
                        if (!gen.isEmpty()) {
                            gen = gen.replaceAll("(?s)^.*?:", "").trim();
                            String[] sentences = gen.split("(?<=[.!?])\\s+");
                            String candidate = Arrays.stream(sentences)
                                    .limit(2)
                                    .collect(Collectors.joining(" "))
                                    .trim();
                            if (candidate.length() > 25) desc = candidate;
                        }
                    }
                }
            }
        } catch (Exception ex) {
            log("HuggingFace fallback: " + ex.getMessage());
        }

        Map<String, Object> result = ordered(
                "teamId",      t.getId(),
                "teamName",    t.getName(),
                "description", desc
        );
        result.put("stats", Map.of(
                "members", memberCount,
                "points",  pts,
                "wins",    wins,
                "matches", played,
                "gd",      gd
        ));
        return result;
    }

    // =========================================================
    //  4. MEMBER AVATARS — DiceBear (URL construite, 0 appel réseau)
    // =========================================================

    public List<Map<String, Object>> getMemberAvatars(Long teamId) {
        require(teamId);
        return memberRepo.findByTeamIdAndIsActiveTrue(teamId).stream().map(m -> {
            String username = m.getUser() != null
                    ? m.getUser().getUsername()
                    : "Player" + m.getUserId();

            String pos   = m.getPosition() != null ? m.getPosition().name() : "CM";
            String style = switch (pos) {
                case "GK" -> "bottts";
                case "CB" -> "adventurer";
                case "FW" -> "fun-emoji";
                default   -> "lorelei";
            };

            return ordered(
                    "memberId", m.getId(),
                    "userId",   m.getUserId(),
                    "username", username,
                    "position", pos,
                    "price",    m.getPrice(),
                    "isActive", m.getIsActive(),
                    "avatar",   "https://api.dicebear.com/7.x/" + style
                            + "/svg?seed=" + enc(username),
                    "style",    style
            );
        }).collect(Collectors.toList());
    }

    // =========================================================
    //  5. WEATHER — wttr.in (GET JSON, sans clé)
    // =========================================================

    public Map<String, Object> getTeamWeather(Long teamId) {
        Team t = require(teamId);

        if (t.getLatitude() == null || t.getLongitude() == null) {
            return ordered(
                    "teamId",      t.getId(),
                    "hasLocation", false,
                    "message",     "No GPS location — edit team to add one"
            );
        }

        try {
            String uri = String.format(
                    "https://wttr.in/%.4f,%.4f?format=j1",
                    t.getLatitude(), t.getLongitude());

            ResponseEntity<String> resp = http.exchange(
                    uri, HttpMethod.GET,
                    new HttpEntity<>(baseHeaders()), String.class);

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                Map<?, ?> data    = mapper.readValue(resp.getBody(), Map.class);
                List<?>   current = (List<?>) data.get("current_condition");

                if (current != null && !current.isEmpty()) {
                    Object condObj = current.get(0);
                    if (condObj instanceof Map<?, ?> cond) {
                        String tempC = str(cond, "temp_C",        "18");
                        String humid = str(cond, "humidity",      "50");
                        String wind  = str(cond, "windspeedKmph", "10");
                        String desc  = weatherDesc(cond);

                        int    tmp       = safeInt(tempC);
                        String condition = (tmp >= 15 && tmp <= 25)
                                ? "✅ Perfect for football"
                                : (tmp < 5 || tmp > 38)
                                ? "⚠️ Difficult conditions"
                                : "🟡 Acceptable conditions";

                        return ordered(
                                "teamId",        t.getId(),
                                "teamName",      t.getName(),
                                "temperature",   tempC + "°C",
                                "description",   desc,
                                "humidity",      humid + "%",
                                "windSpeed",     wind + " km/h",
                                "playCondition", condition,
                                "hasLocation",   true
                        );
                    }
                }
            }
        } catch (Exception ex) {
            log("Weather fallback: " + ex.getMessage());
        }

        return ordered(
                "teamId",      t.getId(),
                "teamName",    t.getName(),
                "hasLocation", true,
                "message",     "Weather data temporarily unavailable"
        );
    }

    // =========================================================
    //  PRIVÉ — helpers
    // =========================================================

    private Team require(Long id) {
        return teamRepo.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team not found"));
    }

    private HttpHeaders baseHeaders() {
        HttpHeaders h = new HttpHeaders();
        h.set("User-Agent", "Mozilla/5.0 (compatible; StadnaBot/1.0)");
        h.set("Accept",     "application/json");
        return h;
    }

    /** Construit un LinkedHashMap à partir de paires clé/valeur varargs */
    private Map<String, Object> ordered(Object... pairs) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length - 1; i += 2)
            m.put(String.valueOf(pairs[i]), pairs[i + 1]);
        return m;
    }

    private String smartDesc(String name, long members, int pts,
                             int wins, int played, int gd) {
        String level = pts >= 20 ? "elite"
                : pts >= 10 ? "competitive"
                : pts >= 3  ? "developing"
                :             "rising";
        String squad = members >= 7 ? "full squad"
                : members >= 5 ? "near-complete roster"
                :                "squad under construction";
        String perf  = played > 0
                ? String.format("%d win%s from %d match%s, GD %+d",
                wins,   wins   != 1 ? "s" : "",
                played, played != 1 ? "es" : "", gd)
                : "yet to play competitively";
        return String.format(
                "%s is a %s football team with a %s. " +
                        "Sitting at %d point%s and recording %s, they bring passion to every game.",
                name, level, squad, pts, pts != 1 ? "s" : "", perf);
    }

    private String weatherDesc(Map<?, ?> cond) {
        try {
            Object descObj = cond.get("weatherDesc");
            if (descObj instanceof List<?> d && !d.isEmpty()) {
                Object first = d.get(0);
                if (first instanceof Map<?, ?> m) {
                    Object val = m.get("value");
                    return val != null ? String.valueOf(val) : "Clear";
                }
            }
        } catch (Exception ignored) {}
        return "Clear";
    }

    /** Lecture sûre depuis Map<?,?> sans getOrDefault */
    private String str(Map<?, ?> m, String key, String def) {
        Object val = m.get(key);
        return val != null ? String.valueOf(val) : def;
    }

    private int safeInt(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (Exception e) { return 20; }
    }

    private String enc(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8"); }
        catch (Exception e) { return s.replaceAll("\\s+", "+"); }
    }

    private void log(String msg) {
        System.out.println("[TeamExternal] " + msg);
    }
}