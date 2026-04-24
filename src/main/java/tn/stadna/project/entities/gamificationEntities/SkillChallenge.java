package tn.stadna.project.entities.gamificationEntities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "skill_challenge")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private int maxScore;

    @Column(nullable = false)
    private String gameType;
}

