package tn.stadna.project.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tournament_matches")
@DiscriminatorValue("TOURNAMENT")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TournamentMatch extends Match {

    @ManyToOne
    @JoinColumn(name = "tournament_id", nullable = true)
    @JsonBackReference(value = "tournament-matches")
    private Tournament tournament;

    @OneToOne(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference(value = "match-info")
    private TournamentMatchInfo tournamentInfo;

    // Helper methods moved from base Match
    public Long getWinnerTeamId() {
        if (getHomeScore() == null || getAwayScore() == null) return null;
        if (getHomeScore() > getAwayScore()) return getHomeTeamId();
        if (getAwayScore() > getHomeScore()) return getAwayTeamId();
        return null;
    }

    public Long getLoserTeamId() {
        if (getHomeScore() == null || getAwayScore() == null) return null;
        if (getHomeScore() > getAwayScore()) return getAwayTeamId();
        if (getAwayScore() > getHomeScore()) return getHomeTeamId();
        return null;
    }

    public boolean isPlayed() {
        return getStatus() == MatchStatus.PLAYED && getHomeScore() != null && getAwayScore() != null;
    }
}
