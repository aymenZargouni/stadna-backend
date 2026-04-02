package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.Booking;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);
    
    List<Booking> findByStadiumId(Long stadiumId);
    
    List<Booking> findByUserIdAndStatus(Long userId, String status);
    
    List<Booking> findByStadiumIdAndStatus(Long stadiumId, String status);
    
    List<Booking> findByStadiumIdAndBookingDate(Long stadiumId, java.time.LocalDate bookingDate);
    
    Optional<Booking> findByIdAndUserId(Long id, Long userId);
}
