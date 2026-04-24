package tn.stadna.project.entities.gamificationEntities;


import jakarta.persistence.*;
import lombok.*;
import tn.stadna.project.entities.User;
import tn.stadna.project.entities.gamificationEntities.FantasyGame;

@Entity
@Table(name = "fantasy_team")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FantasyTeam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String teamName;

    @ManyToOne
    @JoinColumn(name = "fantasy_game_id", nullable = false)
    private FantasyGame fantasyGame;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private Double remainingBudget;

    @Column(nullable = false)
    private Integer totalPoints;

    @Column(columnDefinition = "TEXT")
    private String squadJson;
}
