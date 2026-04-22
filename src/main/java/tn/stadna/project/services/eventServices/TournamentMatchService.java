package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.*;
import tn.stadna.project.repository.TournamentMatchInfoRepository;
import tn.stadna.project.repository.TournamentMatchRepository;
import tn.stadna.project.repository.TournamentRepository;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TournamentMatchService {

    private final TournamentMatchRepository tournamentMatchRepository;
    private final TournamentMatchInfoRepository tournamentMatchInfoRepository;
    private final TournamentRepository tournamentRepository;

    @Transactional
    public TournamentMatch updateScore(Long matchId, Integer homeScore, Integer awayScore) {
        TournamentMatch match = tournamentMatchRepository.findById(matchId)
                .orElseThrow(() -> new RuntimeException("Tournament match not found"));

        TournamentMatchInfo info = tournamentMatchInfoRepository.findByMatchId(matchId)
                .orElseThrow(() -> new RuntimeException("Match info not found"));

        Tournament tournament = match.getTournament();

        // 1. Update Match Score
        match.setHomeScore(homeScore);
        match.setAwayScore(awayScore);
        match.setStatus(Match.MatchStatus.PLAYED);

        // 2. Handle League Logic
        if (tournament.getType() == Tournament.TournamentType.LEAGUE) {
            updateLeaguePoints(info, homeScore, awayScore);
        }

        // 3. Handle Knockout Logic
        if (tournament.getType() == Tournament.TournamentType.KNOCKOUT) {
            handleKnockoutAdvancement(match, info, tournament);
        }

        tournamentMatchInfoRepository.save(info);
        return tournamentMatchRepository.save(match);
    }

    private void updateLeaguePoints(TournamentMatchInfo info, Integer homeScore, Integer awayScore) {
        if (homeScore > awayScore) {
            info.setLeaguePointsHome(3);
            info.setLeaguePointsAway(0);
        } else if (awayScore > homeScore) {
            info.setLeaguePointsHome(0);
            info.setLeaguePointsAway(3);
        } else {
            info.setLeaguePointsHome(1);
            info.setLeaguePointsAway(1);
        }
    }

    private void handleKnockoutAdvancement(TournamentMatch match, TournamentMatchInfo info, Tournament tournament) {
        Long winnerId = match.getWinnerTeamId();
        if (winnerId == null) return; // Draw in knockout? Should handle penalties in real scenario

        info.setWinnerAdvanced(true);

        // If it's the final, set the tournament winner
        if (Boolean.TRUE.equals(info.getIsFinal())) {
            tournament.setWinningTeamId(winnerId);
            tournament.setStatus(Tournament.TournamentStatus.COMPLETED);
            tournamentRepository.save(tournament);
            return;
        }

        // Advance winner to next match
        if (info.getNextMatchId() != null) {
            TournamentMatch nextMatch = tournamentMatchRepository.findById(info.getNextMatchId())
                    .orElseThrow(() -> new RuntimeException("Next match not found"));

            // Determine if winner goes to Home or Away slot
            // Logic: Find both matches that point to this next match, sort by match number
            List<TournamentMatchInfo> predecessors = tournamentMatchInfoRepository.findByNextMatchId(nextMatch.getId());
            predecessors.sort(Comparator.comparing(TournamentMatchInfo::getMatchNumber));

            if (predecessors.get(0).getMatch().getId().equals(match.getId())) {
                nextMatch.setHomeTeamId(winnerId);
            } else {
                nextMatch.setAwayTeamId(winnerId);
            }
            tournamentMatchRepository.save(nextMatch);
        }
    }
}
