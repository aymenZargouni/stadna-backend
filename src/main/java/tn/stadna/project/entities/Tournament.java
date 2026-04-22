package tn.stadna.project.entities;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "tournament")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tournament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TournamentStatus status;

    // Smart Tournament Generator fields
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TournamentType type = TournamentType.KNOCKOUT;

    @Column(name = "number_of_teams")
    private Integer numberOfTeams;

    @Column(name = "current_round")
    private Integer currentRound = 0;

    @Column(name = "generated")
    private Boolean generated = false;

    @Column(name = "winning_team_id")
    private Long winningTeamId;

    @OneToMany(mappedBy = "tournament", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "tournament-matches")
    private List<TournamentMatch> matches;

    @OneToMany(mappedBy = "tournament", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "tournament-infos")
    private List<TournamentMatchInfo> tournamentMatchInfos;

    // Used only for API requests (not persisted). Allows creating/updating a tournament by attaching existing matches.
    @Transient
    private List<Long> matchIds;

    public enum TournamentStatus {
        UPCOMING, ONGOING, COMPLETED, CANCELLED
    }

    public enum TournamentType {
        KNOCKOUT, LEAGUE
    }
}