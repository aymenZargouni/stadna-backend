package tn.stadna.project.services.eventServices;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.*;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.repository.TournamentMatchInfoRepository;
import tn.stadna.project.repository.TournamentRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TournamentGeneratorService {

    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;
    private final TournamentMatchInfoRepository tournamentMatchInfoRepository;

    @Transactional
    public Tournament generateTournament(Long tournamentId, Tournament.TournamentType type, List<Long> teamIds) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new RuntimeException("Tournament not found"));

        int numberOfTeams = teamIds.size();

        // Validate number of teams
        if (numberOfTeams < 2 || numberOfTeams > 32) {
            throw new IllegalArgumentException("Number of teams must be between 2 and 32");
        }

        // Set tournament type and number of teams
        tournament.setType(type);
        tournament.setNumberOfTeams(numberOfTeams);
        tournament.setGenerated(true);
        tournament.setCurrentRound(1);

        // Generate based on tournament type
        if (type == Tournament.TournamentType.KNOCKOUT) {
            generateKnockoutMatches(tournament, teamIds);
        } else {
            generateLeagueMatches(tournament, teamIds);
        }

        return tournamentRepository.save(tournament);
    }

    private void generateKnockoutMatches(Tournament tournament, List<Long> teamIds) {
        int numberOfTeams = teamIds.size();
        // Calculate number of rounds (next power of 2)
        int rounds = (int) Math.ceil(Math.log(numberOfTeams) / Math.log(2));
        int bracketSize = (int) Math.pow(2, rounds);
        int firstRoundMatches = bracketSize / 2;

        LocalDate startDate = tournament.getStartDate();
        List<TournamentMatch> matches = new ArrayList<>();
        List<TournamentMatchInfo> matchInfos = new ArrayList<>();

        // Shuffle teams for random bracket positioning
        List<Long> shuffledTeams = new ArrayList<>(teamIds);
        Collections.shuffle(shuffledTeams);

        // Create matches for all rounds
        int matchNumber = 1;
        for (int round = rounds; round >= 1; round--) {
            int matchesInRound = (int) Math.pow(2, round - 1);
            
            for (int i = 0; i < matchesInRound; i++) {
                // Create match
                TournamentMatch match = new TournamentMatch();
                match.setTournament(tournament);
                match.setMatchDate(startDate.plusDays((rounds - round) * 3L).atStartOfDay()); // 3 days between rounds
                match.setStatus(Match.MatchStatus.SCHEDULED);
                match.setMatchSource(Match.MatchSource.SYSTEM);
                match.setMaxPlayersPerTeam(6);
                match.setHomeTeamParticipants(0);
                match.setAwayTeamParticipants(0);

                // Assign teams for first round matches
                if (round == rounds && i < numberOfTeams / 2) {
                    int teamIndex = i * 2;
                    if (teamIndex < shuffledTeams.size()) {
                        match.setHomeTeamId(shuffledTeams.get(teamIndex));
                    }
                    if (teamIndex + 1 < shuffledTeams.size()) {
                        match.setAwayTeamId(shuffledTeams.get(teamIndex + 1));
                    }
                }

                match = (TournamentMatch) matchRepository.save(match);
                matches.add(match);

                // Create tournament match info
                TournamentMatchInfo info = new TournamentMatchInfo();
                info.setMatch(match);
                info.setTournament(tournament);
                info.setRound(round);
                info.setMatchNumber(matchNumber++);
                info.setIsFinal(round == 1 && matchesInRound == 1);
                matchInfos.add(info);
            }
        }

        // Link matches (winner advances to next round)
        for (int round = rounds; round > 1; round--) {
            int currentRoundStart = getMatchIndex(round, rounds, firstRoundMatches);
            int nextRoundStart = getMatchIndex(round - 1, rounds, firstRoundMatches);
            int matchesInCurrentRound = (int) Math.pow(2, round - 1);
            int matchesInNextRound = matchesInCurrentRound / 2;

            for (int i = 0; i < matchesInNextRound; i++) {
                TournamentMatch nextMatch = matches.get(nextRoundStart + i);
                // First match winner goes to next match home
                matchInfos.get(currentRoundStart + (i * 2)).setNextMatchId(nextMatch.getId());
                // Second match winner goes to next match away
                matchInfos.get(currentRoundStart + (i * 2) + 1).setNextMatchId(nextMatch.getId());
            }
        }

        tournamentMatchInfoRepository.saveAll(matchInfos);
    }

    private void generateLeagueMatches(Tournament tournament, List<Long> teamIds) {
        int numberOfTeams = teamIds.size();
        // Generate all combinations of teams playing each other (round-robin)
        LocalDate startDate = tournament.getStartDate();
        
        List<TournamentMatch> matches = new ArrayList<>();
        List<TournamentMatchInfo> matchInfos = new ArrayList<>();

        int matchNumber = 1;
        for (int i = 0; i < numberOfTeams; i++) {
            for (int j = i + 1; j < numberOfTeams; j++) {
                // Create match
                TournamentMatch match = new TournamentMatch();
                match.setTournament(tournament);
                match.setHomeTeamId(teamIds.get(i));
                match.setAwayTeamId(teamIds.get(j));
                match.setMatchDate(startDate.plusDays(matchNumber - 1).atStartOfDay());
                match.setStatus(Match.MatchStatus.SCHEDULED);
                match.setMatchSource(Match.MatchSource.SYSTEM);
                match.setMaxPlayersPerTeam(6);
                match.setHomeTeamParticipants(0);
                match.setAwayTeamParticipants(0);
                match = (TournamentMatch) matchRepository.save(match);
                matches.add(match);

                // Create tournament match info
                TournamentMatchInfo info = new TournamentMatchInfo();
                info.setMatch(match);
                info.setTournament(tournament);
                info.setRound(1); // All league matches are round 1
                info.setMatchNumber(matchNumber++);
                info.setIsFinal(false);
                matchInfos.add(info);
            }
        }

        tournamentMatchInfoRepository.saveAll(matchInfos);
    }

    private int getMatchIndex(int round, int totalRounds, int firstRoundMatches) {
        int index = 0;
        for (int r = totalRounds; r > round; r--) {
            index += (int) Math.pow(2, r - 1);
        }
        return index;
    }
}

