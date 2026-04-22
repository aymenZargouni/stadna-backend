package tn.stadna.project.services.userServices;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ForumResponse {

    private Long id;
    private String title;
    private String content;
    private Long authorId;
    private String authorUsername;
    private String authorRole;
    private Long parentId;
    private Long replyToAuthorId;
    private String replyToAuthorUsername;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int likeCount;
    private int dislikeCount;
    private String sentimentMood;
    private Double sentimentScore;
    private String sentimentRawLabel;
    /** LIKE, DISLIKE, or null when anonymous / no vote */
    private String userVote;
    private List<ForumResponse> replies = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public String getAuthorUsername() {
        return authorUsername;
    }

    public void setAuthorUsername(String authorUsername) {
        this.authorUsername = authorUsername;
    }

    public String getAuthorRole() {
        return authorRole;
    }

    public void setAuthorRole(String authorRole) {
        this.authorRole = authorRole;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public Long getReplyToAuthorId() {
        return replyToAuthorId;
    }

    public void setReplyToAuthorId(Long replyToAuthorId) {
        this.replyToAuthorId = replyToAuthorId;
    }

    public String getReplyToAuthorUsername() {
        return replyToAuthorUsername;
    }

    public void setReplyToAuthorUsername(String replyToAuthorUsername) {
        this.replyToAuthorUsername = replyToAuthorUsername;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(int likeCount) {
        this.likeCount = likeCount;
    }

    public int getDislikeCount() {
        return dislikeCount;
    }

    public void setDislikeCount(int dislikeCount) {
        this.dislikeCount = dislikeCount;
    }

    public String getSentimentMood() {
        return sentimentMood;
    }

    public void setSentimentMood(String sentimentMood) {
        this.sentimentMood = sentimentMood;
    }

    public Double getSentimentScore() {
        return sentimentScore;
    }

    public void setSentimentScore(Double sentimentScore) {
        this.sentimentScore = sentimentScore;
    }

    public String getSentimentRawLabel() {
        return sentimentRawLabel;
    }

    public void setSentimentRawLabel(String sentimentRawLabel) {
        this.sentimentRawLabel = sentimentRawLabel;
    }

    public String getUserVote() {
        return userVote;
    }

    public void setUserVote(String userVote) {
        this.userVote = userVote;
    }

    public List<ForumResponse> getReplies() {
        return replies;
    }

    public void setReplies(List<ForumResponse> replies) {
        this.replies = replies;
    }
}
