package tn.stadna.project.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.Booking;
import tn.stadna.project.repository.BookingRepository;
import tn.stadna.project.repository.StadiumRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class BookingService {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private StadiumRepository stadiumRepository;

    private final Validator validator;

    public BookingService() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        this.validator = factory.getValidator();
    }

    public Booking createBooking(Booking booking) {
        validateBooking(booking);
        validateTimeLogic(booking);
        calculateTotalPrice(booking);
        return bookingRepository.save(booking);
    }

    @Transactional(readOnly = true)
    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Booking> getBookingById(Long id) {
        return bookingRepository.findById(id);
    }

    public Booking updateBooking(Long id, Booking bookingDetails) {
        Optional<Booking> optionalBooking = bookingRepository.findById(id);
        if (optionalBooking.isEmpty()) {
            throw new RuntimeException("Booking not found with id: " + id);
        }

        Booking existingBooking = optionalBooking.get();
        
        existingBooking.setUserId(bookingDetails.getUserId());
        existingBooking.setStadiumId(bookingDetails.getStadiumId());
        existingBooking.setBookingDate(bookingDetails.getBookingDate());
        existingBooking.setStartTime(bookingDetails.getStartTime());
        existingBooking.setEndTime(bookingDetails.getEndTime());
        existingBooking.setStatus(bookingDetails.getStatus());

        validateBooking(existingBooking);
        validateTimeLogic(existingBooking);
        calculateTotalPrice(existingBooking);

        return bookingRepository.save(existingBooking);
    }

    public void deleteBooking(Long id) {
        if (!bookingRepository.existsById(id)) {
            throw new RuntimeException("Booking not found with id: " + id);
        }
        bookingRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookingsByUserId(Long userId) {
        return bookingRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookingsByStadiumId(Long stadiumId) {
        return bookingRepository.findByStadiumId(stadiumId);
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookingsByUserIdAndStatus(Long userId, String status) {
        return bookingRepository.findByUserIdAndStatus(userId, status);
    }

    @Transactional(readOnly = true)
    public List<Booking> getBookingsByStadiumIdAndDate(Long stadiumId, java.time.LocalDate date) {
        return bookingRepository.findByStadiumIdAndBookingDate(stadiumId, date);
    }

    private void validateBooking(Booking booking) {
        Set<ConstraintViolation<Booking>> violations = validator.validate(booking);
        if (!violations.isEmpty()) {
            String errorMessage = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining(", "));
            throw new IllegalArgumentException("Validation failed: " + errorMessage);
        }
    }

    private void validateTimeLogic(Booking booking) {
        if (booking.getStartTime() != null && booking.getEndTime() != null) {
            if (!booking.getStartTime().isBefore(booking.getEndTime())) {
                throw new IllegalArgumentException("Start time must be before end time");
            }
        }
    }

    private void calculateTotalPrice(Booking booking) {
        if (booking.getStadiumId() != null && booking.getStartTime() != null && booking.getEndTime() != null) {
            stadiumRepository.findById(booking.getStadiumId()).ifPresent(stadium -> {
                Duration duration = Duration.between(booking.getStartTime(), booking.getEndTime());
                double hours = duration.toMinutes() / 60.0;
                double totalPrice = hours * stadium.getPricePerHour();
                booking.setTotalPrice(totalPrice);
            });
            
            // Set default price if stadium not found
            if (booking.getTotalPrice() == null) {
                booking.setTotalPrice(0.0);
            }
        }
    }
}
