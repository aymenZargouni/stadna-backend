package tn.stadna.project.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkillChallengeDTO {
    private Long id;
    private String name;
    private String description;
    private int maxScore;
    private String gameType;
}


