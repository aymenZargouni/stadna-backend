package tn.stadna.project.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.Booking;
import tn.stadna.project.entities.BookingQueue;
import tn.stadna.project.entities.QueueStatus;
import tn.stadna.project.entities.Stadium;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.BookingRepository;
import tn.stadna.project.repository.QueueRepository;
import tn.stadna.project.repository.StadiumRepository;
import tn.stadna.project.repository.UserRepository;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Arrays;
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

    @Autowired
    private QueueRepository queueRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationService notificationService;

    private final Validator validator;

    public BookingService() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        this.validator = factory.getValidator();
    }

    public Object createBooking(Booking booking) {
        validateBooking(booking);
        validateTimeLogic(booking);
        
        // CHECK LIMIT: A user can only have 1 active booking/waitlist per stadium per day
        boolean hasActiveBooking = bookingRepository.existsByUserIdAndStadiumIdAndBookingDateAndStatusIn(
                booking.getUserId(), booking.getStadiumId(), booking.getBookingDate(), 
                Arrays.asList("PENDING", "CONFIRMED", "COMPLETED")
        );
        
        boolean hasActiveQueue = queueRepository.existsByUserIdAndStadiumIdAndBookingDateAndStatusIn(
                booking.getUserId(), booking.getStadiumId(), booking.getBookingDate(),
                Arrays.asList(QueueStatus.WAITING, QueueStatus.PROMOTED)
        );

        if (hasActiveBooking || hasActiveQueue) {
            throw new IllegalArgumentException("Limit reached: You can only book or waitlist once per day for this stadium.");
        }

        calculateTotalPrice(booking);
        
        // Check for overlaps with active bookings
        List<Booking> overlappingBookings = bookingRepository.findOverlappingBookings(
                booking.getStadiumId(), booking.getBookingDate(), booking.getStartTime(), booking.getEndTime());
        
        // Check for overlaps with people already in queue
        List<BookingQueue> overlappingQueue = queueRepository.findOverlappingQueueEntries(
                booking.getStadiumId(), booking.getBookingDate(), booking.getStartTime(), booking.getEndTime(), QueueStatus.WAITING);
        
        if (overlappingBookings.isEmpty() && overlappingQueue.isEmpty()) {
            // No conflicts anywhere - create normal booking with PENDING status
            booking.setStatus("PENDING");
            Booking savedBooking = bookingRepository.save(booking);
            
            // Send Notifications
            notifyUserOfBooking(savedBooking, "CREATION");
            
            return savedBooking;
        } else {
            // Conflict found (either with active booking or queue) - add to waitlist
            return addToQueue(booking);
        }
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
        
        // Store the old status to check for decline
        String oldStatus = existingBooking.getStatus();
        
        existingBooking.setUserId(bookingDetails.getUserId());
        existingBooking.setStadiumId(bookingDetails.getStadiumId());
        existingBooking.setBookingDate(bookingDetails.getBookingDate());
        existingBooking.setStartTime(bookingDetails.getStartTime());
        existingBooking.setEndTime(bookingDetails.getEndTime());
        existingBooking.setStatus(bookingDetails.getStatus());

        validateBooking(existingBooking);
        validateTimeLogic(existingBooking);
        
        // Check for overlaps when updating
        List<Booking> overlaps = bookingRepository.findOverlappingBookingsExcludingId(
                existingBooking.getStadiumId(), existingBooking.getBookingDate(), 
                existingBooking.getStartTime(), existingBooking.getEndTime(), id);
        
        if (!overlaps.isEmpty()) {
            throw new IllegalArgumentException("The updated time slot overlaps with an existing reservation.");
        }
        
        calculateTotalPrice(existingBooking);

        Booking savedBooking = bookingRepository.save(existingBooking);
        bookingRepository.flush();
        
        // Check if booking was declined and trigger queue promotion
        if ("DECLINED".equals(bookingDetails.getStatus()) && !"DECLINED".equals(oldStatus)) {
            promoteNextInQueue(existingBooking.getStadiumId(), existingBooking.getBookingDate(), 
                              existingBooking.getStartTime(), existingBooking.getEndTime());
        }

        return savedBooking;
    }

    public void deleteBooking(Long id) {
        Optional<Booking> bookingToDelete = bookingRepository.findById(id);
        if (bookingToDelete.isPresent()) {
            Booking booking = bookingToDelete.get();
            
            // Delete the booking first and flush to ensure the slot is marked as free
            bookingRepository.delete(booking);
            bookingRepository.flush();
            
            // Now promote next person in queue
            promoteNextInQueue(booking.getStadiumId(), booking.getBookingDate(), 
                              booking.getStartTime(), booking.getEndTime());
        } else {
            throw new RuntimeException("Booking not found with id: " + id);
        }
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

    /**
     * Deletes all bookings with status "DECLINED" from the database.
     * 
     * @return The number of deleted bookings
     */
    public int deleteDeclinedBookings() {
        List<Booking> declinedBookings = bookingRepository.findByStatus("DECLINED");
        int deletedCount = declinedBookings.size();
        
        if (deletedCount > 0) {
            bookingRepository.deleteAll(declinedBookings);
        }
        
        return deletedCount;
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

    // ===== QUEUE MANAGEMENT METHODS =====

    /**
     * Add a booking to the queue
     */
    private BookingQueue addToQueue(Booking booking) {
        // Find max position among overlapping entries
        Integer maxPos = queueRepository.findMaxPositionOfOverlappingEntries(
                booking.getStadiumId(), booking.getBookingDate(), 
                booking.getStartTime(), booking.getEndTime(), QueueStatus.WAITING);
        
        int queuePosition = (maxPos != null) ? maxPos + 1 : 1;
        
        // Get user and stadium entities
        Optional<User> user = userRepository.findById(booking.getUserId());
        Optional<Stadium> stadium = stadiumRepository.findById(booking.getStadiumId());
        
        if (user.isPresent() && stadium.isPresent()) {
            BookingQueue queueEntry = new BookingQueue(
                    user.get(), stadium.get(), booking.getBookingDate(),
                    booking.getStartTime(), booking.getEndTime(), booking.getTotalPrice());
            queueEntry.setQueuePosition(queuePosition);
            
            return queueRepository.save(queueEntry);
        } else {
            throw new RuntimeException("User or Stadium not found");
        }
    }

    /**
     * Get user's queue entries
     */
    @Transactional(readOnly = true)
    public List<BookingQueue> getUserQueueEntries(Long userId) {
        return queueRepository.findByUserId(userId);
    }

    /**
     * Get all queue entries for a stadium and date
     */
    @Transactional(readOnly = true)
    public List<BookingQueue> getQueueByStadiumIdAndDate(Long stadiumId, java.time.LocalDate date) {
        return queueRepository.findByStadiumIdAndBookingDateAndStatusOrderByQueuePositionAsc(
                stadiumId, date, QueueStatus.WAITING);
    }

    /**
     * Get queue entries for a specific time slot
     */
    @Transactional(readOnly = true)
    public List<BookingQueue> getQueueForTimeSlot(Long stadiumId, java.time.LocalDate date, 
                                                   LocalTime startTime, LocalTime endTime) {
        return queueRepository.findByStadiumIdAndBookingDateAndStartTimeAndEndTimeAndStatus(
                stadiumId, date, startTime, endTime, QueueStatus.WAITING);
    }

    /**
     * Promote next person in queue to active booking
     */
    @Transactional
    public Booking promoteNextInQueue(Long stadiumId, java.time.LocalDate date, 
                                  LocalTime startTime, LocalTime endTime) {
        // Fetch the global queue for this stadium/day
        List<BookingQueue> waitlist = queueRepository.findByStadiumIdAndBookingDateAndStatusOrderByQueuePositionAsc(
                stadiumId, date, QueueStatus.WAITING);
        
        for (BookingQueue queueEntry : waitlist) {
            // Check if this user's slot is now clear of any overlapping active bookings
            List<Booking> activeOverlaps = bookingRepository.findOverlappingBookings(
                    stadiumId, date, queueEntry.getStartTime(), queueEntry.getEndTime());
            
            if (activeOverlaps.isEmpty()) {
                // Promote this user
                Booking promotedBooking = new Booking();
                promotedBooking.setUserId(queueEntry.getUser().getId());
                promotedBooking.setStadiumId(queueEntry.getStadium().getId());
                promotedBooking.setBookingDate(queueEntry.getBookingDate());
                promotedBooking.setStartTime(queueEntry.getStartTime());
                promotedBooking.setEndTime(queueEntry.getEndTime());
                promotedBooking.setTotalPrice(queueEntry.getTotalPrice());
                promotedBooking.setStatus("PENDING"); 
                promotedBooking.setPromotedAt(java.time.LocalDateTime.now());
                
                Booking savedBooking = bookingRepository.save(promotedBooking);
                
                // Delete from queue
                queueRepository.delete(queueEntry);
                
                // Update positions of remaining users
                updateQueuePositions(stadiumId, date, null, null);

                // Notify user
                notifyUserOfBooking(savedBooking, "PROMOTION");
                
                return savedBooking;
            }
        }
        
        return null;
    }

    private void notifyUserOfBooking(Booking booking, String type) {
        userRepository.findById(booking.getUserId()).ifPresent(user -> {
            stadiumRepository.findById(booking.getStadiumId()).ifPresent(stadium -> {
                String message = type.equals("PROMOTION") 
                    ? "Good news! You have been promoted for your booking at " + stadium.getName() + ". You have 1 hour to confirm."
                    : "Your reservation at " + stadium.getName() + " has been created. Please confirm within 1 hour.";
                
                // Internal notification
                notificationService.sendNotification(user.getId(), message, type);
            });
        });
    }

    public Booking confirmBooking(Long id) {
        Optional<Booking> optional = bookingRepository.findById(id);
        if (optional.isPresent()) {
            Booking booking = optional.get();
            if (booking.getStatus().equals("PENDING")) {
                booking.setStatus("CONFIRMED");
                return bookingRepository.save(booking);
            }
        }
        throw new RuntimeException("Booking not found or not in PENDING state");
    }

    @Transactional
    public void cleanupExpiredBookings() {
        java.time.LocalDateTime cutoff = java.time.LocalDateTime.now().minusHours(1);
        List<Booking> expiredBookings = bookingRepository.findAll().stream()
                .filter(b -> b.getStatus().equals("PENDING") && b.getCreatedAt().isBefore(cutoff))
                .collect(Collectors.toList());

        for (Booking booking : expiredBookings) {
            Long stadiumId = booking.getStadiumId();
            java.time.LocalDate date = booking.getBookingDate();
            LocalTime start = booking.getStartTime();
            LocalTime end = booking.getEndTime();
            
            bookingRepository.delete(booking);
            bookingRepository.flush();
            
            // Promote next person
            promoteNextInQueue(stadiumId, date, start, end);
        }
    }

    /**
     * Update queue positions after promotion
     */
    private void updateQueuePositions(Long stadiumId, java.time.LocalDate date, 
                                   LocalTime startTime, LocalTime endTime) {
        // Fetch all waiting entries for this stadium/day ordered by their arrival time
        List<BookingQueue> waitlist = queueRepository.findByStadiumIdAndBookingDateAndStatusOrderByQueuePositionAsc(
                stadiumId, date, QueueStatus.WAITING);
        
        for (int i = 0; i < waitlist.size(); i++) {
            BookingQueue current = waitlist.get(i);
            int newPos = 1;
            
            // Check all entries that arrived before this one
            for (int j = 0; j < i; j++) {
                BookingQueue previous = waitlist.get(j);
                
                // If they overlap, current must be at least previous.pos + 1
                if (current.getStartTime().isBefore(previous.getEndTime()) && 
                    current.getEndTime().isAfter(previous.getStartTime())) {
                    newPos = Math.max(newPos, previous.getQueuePosition() + 1);
                }
            }
            
            current.setQueuePosition(newPos);
            queueRepository.save(current);
        }
    }

    /**
     * Cancel queue entry
     */
    @Transactional
    public void cancelQueueEntry(Long queueId) {
        Optional<BookingQueue> queueEntry = queueRepository.findById(queueId);
        if (queueEntry.isPresent()) {
            BookingQueue entry = queueEntry.get();
            queueRepository.delete(entry);
            
            // Update positions of remaining queue entries
            updateQueuePositions(entry.getStadium().getId(), entry.getBookingDate(), 
                             entry.getStartTime(), entry.getEndTime());
        }
    }

    
    /**
     * Get queue count for time slot
     */
    @Transactional(readOnly = true)
    public int getQueueCount(Long stadiumId, java.time.LocalDate date,
                           LocalTime startTime, LocalTime endTime) {
        return queueRepository.countByStadiumIdAndBookingDateAndStartTimeAndEndTimeAndStatus(
                stadiumId, date, startTime, endTime, QueueStatus.WAITING);
    }
}
 