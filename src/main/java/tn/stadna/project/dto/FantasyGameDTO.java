package tn.stadna.project.dto;

import lombok.*;
import tn.stadna.project.entities.FantasyGame.FantasyGameStatus;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FantasyGameDTO {

    private Long id;
    private Long tournamentId;
    private String tournamentName;
    private Double budget;
    private FantasyGameStatus status;
}