package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.BookingQueue;
import tn.stadna.project.entities.QueueStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface QueueRepository extends JpaRepository<BookingQueue, Long> {

    // Find queue entries by user
    List<BookingQueue> findByUserId(Long userId);
    
    // Find queue entries by stadium and date/time
    List<BookingQueue> findByStadiumIdAndBookingDateAndStartTimeAndEndTime(
            Long stadiumId, LocalDate bookingDate, LocalTime startTime, LocalTime endTime);
    
    // Find queue entries by stadium, date, time, and status
    List<BookingQueue> findByStadiumIdAndBookingDateAndStartTimeAndEndTimeAndStatus(
            Long stadiumId, LocalDate bookingDate, LocalTime startTime, LocalTime endTime, QueueStatus status);
    
    // Find queue entries by status
    List<BookingQueue> findByStatus(QueueStatus status);
    
    // Find queue entries by stadium and status
    List<BookingQueue> findByStadiumIdAndStatus(Long stadiumId, QueueStatus status);
    
    // Find queue entries by stadium, date, and status
    List<BookingQueue> findByStadiumIdAndBookingDateAndStatus(
            Long stadiumId, LocalDate bookingDate, QueueStatus status);
            
    // Check if user already has an active queue entry for a stadium on a specific date
    boolean existsByUserIdAndStadiumIdAndBookingDateAndStatusIn(
            Long userId, Long stadiumId, LocalDate bookingDate, List<QueueStatus> statuses);
    
    // Get next person in queue for specific time slot
    Optional<BookingQueue> findFirstByStadiumIdAndBookingDateAndStartTimeAndEndTimeAndStatusOrderByQueuePositionAsc(
            Long stadiumId, LocalDate bookingDate, LocalTime startTime, LocalTime endTime, QueueStatus status);
    
    // Count queue entries by stadium, date, and time
    int countByStadiumIdAndBookingDateAndStartTimeAndEndTimeAndStatus(
            Long stadiumId, LocalDate bookingDate, LocalTime startTime, LocalTime endTime, QueueStatus status);
    
    // Find overlapping queue entries (conflict detection)
    @Query("SELECT q FROM BookingQueue q WHERE q.stadium.id = :stadiumId AND q.bookingDate = :date " +
           "AND q.status = :status " +
           "AND q.startTime < :endTime AND q.endTime > :startTime")
    List<BookingQueue> findOverlappingQueueEntries(
            @Param("stadiumId") Long stadiumId, 
            @Param("date") LocalDate date, 
            @Param("startTime") LocalTime startTime, 
            @Param("endTime") LocalTime endTime,
            @Param("status") QueueStatus status);
    
    // Find max queue position among overlapping entries
    @Query("SELECT MAX(q.queuePosition) FROM BookingQueue q WHERE q.stadium.id = :stadiumId AND q.bookingDate = :date " +
           "AND q.status = :status " +
           "AND q.startTime < :endTime AND q.endTime > :startTime")
    Integer findMaxPositionOfOverlappingEntries(
            @Param("stadiumId") Long stadiumId, 
            @Param("date") LocalDate date, 
            @Param("startTime") LocalTime startTime, 
            @Param("endTime") LocalTime endTime,
            @Param("status") QueueStatus status);
    
    // Find all waiting entries for a stadium ordered by position
    List<BookingQueue> findByStadiumIdAndBookingDateAndStatusOrderByQueuePositionAsc(
            Long stadiumId, LocalDate bookingDate, QueueStatus status);
    
    // Delete queue entries by user
    void deleteByUserId(Long userId);
    
    // Delete queue entries by status
    void deleteByStatus(QueueStatus status);
    
    // Delete specific queue entry
    void deleteById(Long id);
}
