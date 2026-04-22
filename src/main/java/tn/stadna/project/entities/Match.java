package tn.stadna.project.entities;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.persistence.*;
import lombok.*;
import java.util.List;
import java.time.LocalDateTime;

@Entity
@Table(name = "matches")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "match_category")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type",
    defaultImpl = TournamentMatch.class
)
@JsonSubTypes({
    @JsonSubTypes.Type(value = TournamentMatch.class, name = "TOURNAMENT"),
    @JsonSubTypes.Type(value = CasualMatch.class, name = "CASUAL")
})
public abstract class Match {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_date", nullable = false)
    private LocalDateTime matchDate;

    @Column(name = "home_score")
    private Integer homeScore;

    @Column(name = "away_score")
    private Integer awayScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchStatus status = MatchStatus.SCHEDULED;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_source", nullable = false)
    private MatchSource matchSource = MatchSource.ADMIN;

    @Column(name = "max_players_per_team")
    private Integer maxPlayersPerTeam = 6;

    @Column(name = "home_team_participants")
    private Integer homeTeamParticipants = 0;

    @Column(name = "away_team_participants")
    private Integer awayTeamParticipants = 0;

    @Column(name = "home_team_id")
    private Long homeTeamId;

    @Column(name = "away_team_id")
    private Long awayTeamId;

    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "match-participants")
    private List<MatchParticipant> participants;

    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "match-interactions")
    private List<UserMatchInteraction> interactions;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_type")
    private MatchType matchType;

    // --- TRANSIENT AI & MAP METADATA (Not stored in DB) ---
    @Transient
    private Double aiScore;

    @Transient
    private boolean recommendedByAi;

    @Transient
    private Double latitude;

    @Transient
    private Double longitude;

    @Transient
    private Double occurrenceProbability;

    @Transient
    private String homeTeamName;

    @Transient
    private String awayTeamName;

    @Transient
    private String safetyWarning;

    public enum MatchStatus {
        SCHEDULED, PLAYED, CANCELLED
    }

    public enum MatchSource {
        USER, ADMIN, SYSTEM
    }

    public enum MatchType {
        TOURNAMENT, CASUAL
    }

    // Helper methods for spot management
    public Integer getHomeTeamSpotsAvailable() {
        if (maxPlayersPerTeam == null) return 0;
        return maxPlayersPerTeam - (homeTeamParticipants != null ? homeTeamParticipants : 0);
    }

    public Integer getAwayTeamSpotsAvailable() {
        if (maxPlayersPerTeam == null) return 0;
        return maxPlayersPerTeam - (awayTeamParticipants != null ? awayTeamParticipants : 0);
    }

    public void incrementHomeTeamParticipants() {
        if (homeTeamParticipants == null) homeTeamParticipants = 0;
        homeTeamParticipants++;
    }

    public void decrementHomeTeamParticipants() {
        if (homeTeamParticipants == null) homeTeamParticipants = 0;
        if (homeTeamParticipants > 0) homeTeamParticipants--;
    }

    public void incrementAwayTeamParticipants() {
        if (awayTeamParticipants == null) awayTeamParticipants = 0;
        awayTeamParticipants++;
    }

    public void decrementAwayTeamParticipants() {
        if (awayTeamParticipants == null) awayTeamParticipants = 0;
        if (awayTeamParticipants > 0) awayTeamParticipants--;
    }
}