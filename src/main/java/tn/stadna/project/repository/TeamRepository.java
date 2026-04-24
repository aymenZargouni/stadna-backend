package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.Team;

import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Optional<Team> findByName(String name);
    List<Team> findByCaptainId(Long captainId);;
    List<Team> findByStatus(Team.TeamStatus status);
    List<Team> findAllByStatus(Team.TeamStatus status);
    @Query("""
    SELECT t FROM Team t
    WHERE t.status = 'ACTIVE'
      AND t.latitude IS NOT NULL
      AND (6371 * acos(
            cos(radians(:lat)) * cos(radians(t.latitude)) *
            cos(radians(t.longitude) - radians(:lng)) +
            sin(radians(:lat)) * sin(radians(t.latitude))
          )) <= :radiusKm
    ORDER BY (6371 * acos(
            cos(radians(:lat)) * cos(radians(t.latitude)) *
            cos(radians(t.longitude) - radians(:lng)) +
            sin(radians(:lat)) * sin(radians(t.latitude))
          )) ASC
    """)
    List<Team> findNearby(@Param("lat") double lat, @Param("lng") double lng, @Param("radiusKm") double radiusKm);

}