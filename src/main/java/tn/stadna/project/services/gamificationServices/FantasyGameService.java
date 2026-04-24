package tn.stadna.project.services.gamificationServices;


import tn.stadna.project.dto.FantasyGameDTO;

import java.util.List;

public interface FantasyGameService {

    FantasyGameDTO createFantasyGame(FantasyGameDTO dto);

    FantasyGameDTO getFantasyGameById(Long id);

    List<FantasyGameDTO> getAllFantasyGames();

    FantasyGameDTO updateFantasyGame(Long id, FantasyGameDTO dto);

    void deleteFantasyGame(Long id);

    void notifyAllUsers(Long id);
}
