package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.Tournament;

import java.time.LocalDate;
import java.util.List;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {

    // Search by name (case-insensitive)
    @Query("SELECT t FROM Tournament t WHERE LOWER(t.name) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")
    List<Tournament> searchByName(@Param("searchTerm") String searchTerm);

    // Filter by status
    List<Tournament> findByStatus(Tournament.TournamentStatus status);

    // Filter by date range
    @Query("SELECT t FROM Tournament t WHERE t.startDate >= :startDate AND t.endDate <= :endDate")
    List<Tournament> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    // Filter by status and date range
    @Query("SELECT t FROM Tournament t WHERE t.status = :status AND t.startDate >= :startDate AND t.endDate <= :endDate")
    List<Tournament> findByStatusAndDateRange(
            @Param("status") Tournament.TournamentStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    // Combined search and filter
    @Query("SELECT t FROM Tournament t WHERE " +
           "(:searchTerm IS NULL OR LOWER(t.name) LIKE LOWER(CONCAT('%', :searchTerm, '%'))) AND " +
           "(:status IS NULL OR t.status = :status) AND " +
           "(:startDate IS NULL OR t.startDate >= :startDate) AND " +
           "(:endDate IS NULL OR t.endDate <= :endDate)")
    List<Tournament> findWithFilters(
            @Param("searchTerm") String searchTerm,
            @Param("status") Tournament.TournamentStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
