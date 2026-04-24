package tn.stadna.project.entities.gamificationEntities;



import jakarta.persistence.*;
import lombok.*;
import tn.stadna.project.entities.Tournament;

import java.time.LocalDateTime;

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
    private String fantasyGameName;

    @Column(nullable = false)
    private Double budget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FantasyGameStatus status;

    @Column
    private LocalDateTime publishDate;

    @Column
    private LocalDateTime finishDate;

    public enum FantasyGameStatus {
        UPCOMING, ACTIVE, FINISHED
    }
}

