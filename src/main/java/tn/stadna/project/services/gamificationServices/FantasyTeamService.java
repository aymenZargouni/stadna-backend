package tn.stadna.project.services.gamificationServices;


import tn.stadna.project.dto.FantasyTeamDTO;

import java.util.List;

public interface FantasyTeamService {

    FantasyTeamDTO joinGame(Long fantasyGameId, Long userId,String teamName);

    FantasyTeamDTO getFantasyTeamById(Long id);

    List<FantasyTeamDTO> getAllFantasyTeams();

    FantasyTeamDTO updateFantasyTeam(Long id, FantasyTeamDTO dto);

    void leaveGame(Long id);

    List<FantasyTeamDTO> getLeaderboard(Long fantasyGameId);
}