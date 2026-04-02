package tn.stadna.project.entities;

import jakarta.persistence.*;
import lombok.*;
import tn.stadna.project.entities.Tournament;

@Entity
@Table(name = "fantasy_game")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FantasyGame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tournament_id", nullable = false)
   private Tournament tournament;

    @Column(nullable = false)
    private Double budget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FantasyGameStatus status;

    public enum FantasyGameStatus {
        UPCOMING, ACTIVE, FINISHED
    }
}
