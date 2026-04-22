package tn.stadna.project.services.userServices;

public class ForumVoteRequest {

    /**
     * LIKE, DISLIKE, or NONE (remove vote).
     */
    private String vote;

    public String getVote() {
        return vote;
    }

    public void setVote(String vote) {
        this.vote = vote;
    }
}
