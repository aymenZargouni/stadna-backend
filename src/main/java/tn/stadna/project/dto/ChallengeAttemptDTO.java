package tn.stadna.project.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChallengeAttemptDTO {
    private Long id;
    private Long userId;
    private String username;
    private Long challengeId;
    private int score;
    private LocalDateTime attemptTime;
}


