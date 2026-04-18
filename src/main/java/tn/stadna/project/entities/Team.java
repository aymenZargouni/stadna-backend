package tn.stadna.project.entities;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(
        name = "teams",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_team_name", columnNames = {"name"})
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Team {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ===== NAME =====
    @NotBlank(message = "Team name is required")
    @Size(max = 100, message = "Name max 100 characters")
    @Column(nullable = false, length = 100)
    private String name;

    // ===== DATE =====
    @Column(name = "creation_date", nullable = false)
    private LocalDateTime creationDate;
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TeamStatus status = TeamStatus.ACTIVE;

    @Column(name = "match_id")
    private Long matchId;

    @Builder.Default
    @Column(name = "max_members", nullable = false)
    private Integer maxMembers = 7;
    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    // L'enum (à mettre à la fin de la classe Team ou dans un fichier séparé)
    public enum TeamStatus {
        ACTIVE, IN_MATCH, CLOSED,BUILDING
    }

    // ===== CAPTAIN FK =====
    @NotNull(message = "Captain is required")
    @Column(name = "captain_id", nullable = false)
    private Long captainId;

    // ===== JOINTEUR USER =====
    @JsonIgnoreProperties({"password"})
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "captain_id", insertable = false, updatable = false)
    private User captain;

    // ===== TEAM MEMBERS =====
    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<TeamMember> members;

    // ===== TEAM RANKINGS =====
    @OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TeamRanking> rankings;





    // ===== AUTO DATE =====
    @PrePersist
    void onCreate() {
        this.creationDate = LocalDateTime.now();
    }
}