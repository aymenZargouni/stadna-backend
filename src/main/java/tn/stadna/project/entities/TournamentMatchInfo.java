package tn.stadna.project.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tournament_match_info")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentMatchInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @JsonBackReference(value = "match-info")
    @OneToOne
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private Match match;
    @JsonBackReference(value = "tournament-infos")
    @ManyToOne
    @JoinColumn(name = "tournament_id", nullable = false)
    private Tournament tournament;

    @Column(name = "round")
    private Integer round = 1;

    @Column(name = "match_number")
    private Integer matchNumber = 1;

    @Column(name = "next_match_id")
    private Long nextMatchId;

    @Column(name = "is_final")
    private Boolean isFinal = false;

    // League tournament points tracking
    @Column(name = "league_points_home")
    private Integer leaguePointsHome;

    @Column(name = "league_points_away")
    private Integer leaguePointsAway;

    // For knockout: track which team advanced (for display purposes)
    @Column(name = "winner_advanced")
    private Boolean winnerAdvanced = false;
}
