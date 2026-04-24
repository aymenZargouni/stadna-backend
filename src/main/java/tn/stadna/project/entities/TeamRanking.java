package tn.stadna.project.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Entity
@Table(
        name = "team_rankings",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_team_season", columnNames = {"team_id", "season"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamRanking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ===== FK =====
    @NotNull(message = "Team is required")
    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @ManyToOne(fetch = FetchType.EAGER)
    @JsonIgnore
    @JoinColumn(name = "team_id", insertable = false, updatable = false)
    private Team team;

    // ===== BASE =====
    @NotNull(message = "Season is required")
    @Column(nullable = false)
    private Integer season;

    @NotNull
    @Min(0)
    @Column(nullable = false)
    private Integer points;

    @NotNull
    @Min(0)
    @Column(nullable = false)
    private Integer position;

    // ===== STATS =====
    @Builder.Default
    @Min(0)
    @Column(nullable = false)
    private Integer matchesPlayed = 0;

    @Builder.Default
    @Min(0)
    @Column(nullable = false)
    private Integer wins = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer goalDifference = 0;
}