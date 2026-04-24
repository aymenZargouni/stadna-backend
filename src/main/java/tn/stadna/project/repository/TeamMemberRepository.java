package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.Team;
import tn.stadna.project.entities.TeamMember;

import java.util.List;
import java.util.Optional;

public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {

    List<TeamMember> findByTeamId(Long teamId);

    Optional<TeamMember> findByTeamIdAndUserId(Long teamId, Long userId);
    List<TeamMember> findAllByTeamId(Long teamId);
    long countByTeamId(Long teamId);
    boolean existsByUserIdAndTeamIdNot(Long userId, Long teamId);
    // check user already in ACTIVE team
    boolean existsByUserIdAndIsActiveTrue(Long userId);
    // get pending requests
    List<TeamMember> findByTeamIdAndIsActiveFalse(Long teamId);

    // delete all pending requests for user
    void deleteByUserIdAndIsActiveFalse(Long userId);

    // count active members
    long countByTeamIdAndIsActiveTrue(Long teamId);
    boolean existsByUserIdAndTeamId(Long userId, Long teamId);
    List<TeamMember> findAllByTeamIdAndIsActiveTrue(Long teamId);// éviter doublons

    Optional<TeamMember> findByUserIdAndIsActiveTrue(Long userId);
    List<TeamMember> findByUserIdAndIsActiveFalse(Long userId);
    boolean existsByUserIdAndTeam_StatusIn(Long userId, List<Team.TeamStatus> statuses);

    List<TeamMember> findByTeamIdAndIsActiveTrue(Long teamId);
    @Query("SELECT COUNT(tm) > 0 FROM TeamMember tm JOIN tm.team t WHERE tm.userId = :userId AND t.status IN :statuses")
    boolean existsByUserIdAndTeamStatusIn(
            @Param("userId") Long userId,
            @Param("statuses") List<Team.TeamStatus> statuses
    );
    void deleteAllByTeamId(Long teamId);
    List<TeamMember> findByUserId(Long userId);

}