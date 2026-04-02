package tn.stadna.project.entities;

import jakarta.persistence.*;
import lombok.*;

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
}