package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.Booking;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);
    
    List<Booking> findByStadiumId(Long stadiumId);
    
    List<Booking> findByUserIdAndStatus(Long userId, String status);
    
    List<Booking> findByStadiumIdAndStatus(Long stadiumId, String status);
    
    List<Booking> findByStadiumIdAndBookingDate(Long stadiumId, java.time.LocalDate bookingDate);
    
    List<Booking> findByStadiumIdAndBookingDateAndStartTimeAndEndTime(
            Long stadiumId, java.time.LocalDate bookingDate, 
            java.time.LocalTime startTime, java.time.LocalTime endTime);
    
    List<Booking> findByStatus(String status);
    
    boolean existsByUserIdAndStadiumIdAndBookingDateAndStatusIn(
            Long userId, Long stadiumId, java.time.LocalDate bookingDate, List<String> statuses);
    
    @Query("SELECT b FROM Booking b WHERE b.stadiumId = :stadiumId AND b.bookingDate = :date " +
           "AND b.status NOT IN ('CANCELLED', 'DECLINED') " +
           "AND b.startTime < :endTime AND b.endTime > :startTime")
    List<Booking> findOverlappingBookings(
            @Param("stadiumId") Long stadiumId, 
            @Param("date") LocalDate date, 
            @Param("startTime") LocalTime startTime, 
            @Param("endTime") LocalTime endTime);

    @Query("SELECT b FROM Booking b WHERE b.stadiumId = :stadiumId AND b.bookingDate = :date " +
           "AND b.id <> :id " +
           "AND b.status NOT IN ('CANCELLED', 'DECLINED') " +
           "AND b.startTime < :endTime AND b.endTime > :startTime")
    List<Booking> findOverlappingBookingsExcludingId(
            @Param("stadiumId") Long stadiumId, 
            @Param("date") LocalDate date, 
            @Param("startTime") LocalTime startTime, 
            @Param("endTime") LocalTime endTime,
            @Param("id") Long id);

    Optional<Booking> findByIdAndUserId(Long id, Long userId);
}
