package tn.stadna.project.dto;

public class AttemptRequestDTO {
    private Long userId;
    private int score;

    // Getters
    public Long getUserId() { return userId; }
    public int getScore() { return score; }

    // Setters
    public void setUserId(Long userId) { this.userId = userId; }
    public void setScore(int score) { this.score = score; }
}


