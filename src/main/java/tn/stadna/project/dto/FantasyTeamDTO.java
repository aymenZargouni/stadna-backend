package tn.stadna.project.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FantasyTeamDTO {

    private Long id;
    private Long fantasyGameId;
    private Long userId;
    private String username;
    private Double remainingBudget;
    private Integer totalPoints;
}