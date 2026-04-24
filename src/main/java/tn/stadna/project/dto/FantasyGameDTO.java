package tn.stadna.project.dto;

import lombok.*;
import tn.stadna.project.entities.gamificationEntities.FantasyGame.FantasyGameStatus;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FantasyGameDTO {

    private Long id;
    private Long tournamentId;
    private String tournamentName;
    private String fantasyGameName;
    private Double budget;
    private FantasyGameStatus status;
    private LocalDateTime publishDate;
    private LocalDateTime finishDate;
}