package tn.stadna.project.services;

import tn.stadna.project.dto.FantasyTeamDTO;

import java.util.List;

public interface FantasyTeamService {

    FantasyTeamDTO joinGame(Long fantasyGameId, Long userId);

    FantasyTeamDTO getFantasyTeamById(Long id);

    List<FantasyTeamDTO> getAllFantasyTeams();

    FantasyTeamDTO updateFantasyTeam(Long id, FantasyTeamDTO dto);

    void leaveGame(Long id);
}