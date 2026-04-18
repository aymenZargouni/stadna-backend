package tn.stadna.project.entities;
import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Match {
    
    @Transient
    private boolean recommendedByAi;

    @Transient
    private double aiScore;

    @Transient
    private Double occurrenceProbability;

    @Transient
    @com.fasterxml.jackson.annotation.JsonProperty("latitude")
    private Double latitude;

    @Transient
    @com.fasterxml.jackson.annotation.JsonProperty("longitude")
    private Double longitude;

    @Transient
    private String safetyWarning;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tournament_id", nullable = true)
    @JsonBackReference(value = "tournament-matches")
    private Tournament tournament;


    @Column(name = "home_team_id")
    private Long homeTeamId;

    @Column(name = "away_team_id")
    private Long awayTeamId;

    @Column(name = "match_date", nullable = false)
    private LocalDateTime matchDate;

    @Column(name = "home_score")
    private Integer homeScore;

    @Column(name = "away_score")
    private Integer awayScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchStatus status;

    // Link to tournament structure info (separate table)
    @OneToOne(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "match-info")
    private TournamentMatchInfo tournamentInfo;

    @Column(name = "max_players_per_team")
    private Integer maxPlayersPerTeam = 6; // Default to 6 per team

    @Column(name = "home_team_participants")
    private Integer homeTeamParticipants = 0;

    @Column(name = "away_team_participants")
    private Integer awayTeamParticipants = 0;

    public enum MatchStatus {
        SCHEDULED, PLAYED, CANCELLED
    }

    public enum MatchType {
        TOURNAMENT,  // Official tournament matches
        CASUAL       // Friend pickup matches
    }

    @Enumerated(EnumType.STRING)
    @Column(name = "match_type", nullable = false)
    private MatchType matchType = MatchType.TOURNAMENT;

    // For casual matches - who created it
    @Column(name = "creator_user_id")
    private Long creatorUserId;

    // For casual matches - skill level preference
    @Enumerated(EnumType.STRING)
    @Column(name = "skill_level")
    private SkillLevel skillLevel;

    // For casual matches - privacy
    @Column(name = "is_private")
    private Boolean isPrivate = false;

    // For casual matches - private match code
    @Column(name = "match_code", length = 20)
    private String matchCode;

    // For casual matches - description/notes
    @Column(name = "description", length = 500)
    private String description;

    public enum SkillLevel {
        BEGINNER, INTERMEDIATE, ADVANCED, ANY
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

    public boolean isHomeTeamFull() {
        return getHomeTeamSpotsAvailable() <= 0;
    }

    public boolean isAwayTeamFull() {
        return getAwayTeamSpotsAvailable() <= 0;
    }

    public boolean areBothTeamsFull() {
        return isHomeTeamFull() && isAwayTeamFull();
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

    // Tournament helper methods
    public Long getWinnerTeamId() {
        if (homeScore == null || awayScore == null) return null;
        if (homeScore > awayScore) return homeTeamId;
        if (awayScore > homeScore) return awayTeamId;
        return null; // Draw - no winner
    }

    public Long getLoserTeamId() {
        if (homeScore == null || awayScore == null) return null;
        if (homeScore > awayScore) return awayTeamId;
        if (awayScore > homeScore) return homeTeamId;
        return null; // Draw - no loser
    }

    public boolean isPlayed() {
        return status == MatchStatus.PLAYED && homeScore != null && awayScore != null;
    }
}