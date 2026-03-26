package tn.stadna.project.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(
        name = "team_rankings",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_team_season", columnNames = {"team_id", "season"})
        }
)
public class TeamRanking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK ID
    @NotNull
    @Column(name = "team_id", nullable = false)
    private Long teamId;

    // 🔥 JOINTEUR TEAM
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "team_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false
    )
    private Team team;

    @NotNull
    @Column(nullable = false)
    private Integer season; // مثال: 2026

    @NotNull
    @Min(0)
    private Integer points;

    @NotNull
    @Min(0)
    private Integer position;

    // ===== GETTERS & SETTERS =====

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
        if (team != null) {
            this.teamId = team.getId();
        }
    }

    public Integer getSeason() {
        return season;
    }

    public void setSeason(Integer season) {
        this.season = season;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public Integer getPosition() {
        return position;
    }

    public void setPosition(Integer position) {
        this.position = position;
    }
}