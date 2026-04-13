package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.Team;

import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByName(String name);
    List<Team> findByCaptainId(Long captainId);;
    List<Team> findByStatus(Team.TeamStatus status);
    List<Team> findAllByStatus(Team.TeamStatus status);

}