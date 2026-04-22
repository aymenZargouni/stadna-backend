package tn.stadna.project.controller.BookingManagementController;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.Booking;
import tn.stadna.project.entities.BookingQueue;
import tn.stadna.project.scheduler.BookingCleanupScheduler;
import tn.stadna.project.services.BookingService;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "*")
public class BookingController {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingCleanupScheduler cleanupScheduler;

    @PostMapping
    public ResponseEntity<Object> createBooking(@Valid @RequestBody Booking booking) {
        try {
            Object result = bookingService.createBooking(booking);
            return ResponseEntity.status(HttpStatus.CREATED).body(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Validation error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to create booking"));
        }
    }

    @GetMapping
    public ResponseEntity<List<Booking>> getAllBookings() {
        List<Booking> bookings = bookingService.getAllBookings();
        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> getBookingById(@PathVariable Long id) {
        Optional<Booking> booking = bookingService.getBookingById(id);
        if (booking.isPresent()) {
            return ResponseEntity.ok(booking.get());
        } else {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(createErrorResponse("Not found", "Booking not found with id: " + id));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> updateBooking(@PathVariable Long id, @Valid @RequestBody Booking bookingDetails) {
        try {
            Booking updatedBooking = bookingService.updateBooking(id, bookingDetails);
            return ResponseEntity.ok(updatedBooking);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Validation error", e.getMessage()));
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(createErrorResponse("Not found", e.getMessage()));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to update booking"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> deleteBooking(@PathVariable Long id) {
        try {
            bookingService.deleteBooking(id);
            return ResponseEntity.ok(createSuccessResponse("Booking deleted successfully"));
        } catch (RuntimeException e) {
            if (e.getMessage().contains("not found")) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(createErrorResponse("Not found", e.getMessage()));
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to delete booking"));
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<Booking>> getBookingsByUserId(@PathVariable Long userId) {
        List<Booking> bookings = bookingService.getBookingsByUserId(userId);
        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/stadium/{stadiumId}")
    public ResponseEntity<List<Booking>> getBookingsByStadiumId(@PathVariable Long stadiumId) {
        List<Booking> bookings = bookingService.getBookingsByStadiumId(stadiumId);
        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/user/{userId}/status/{status}")
    public ResponseEntity<List<Booking>> getBookingsByUserIdAndStatus(
            @PathVariable Long userId, 
            @PathVariable String status) {
        List<Booking> bookings = bookingService.getBookingsByUserIdAndStatus(userId, status);
        return ResponseEntity.ok(bookings);
    }

    @PostMapping("/{id}/confirm-payment")
    public ResponseEntity<Object> confirmBooking(@PathVariable Long id) {
        try {
            Booking confirmed = bookingService.confirmBooking(id);
            return ResponseEntity.ok(confirmed);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(createErrorResponse("Action failed", e.getMessage()));
        }
    }

    @GetMapping("/stadium/{stadiumId}/date/{date}")
    public ResponseEntity<Object> getBookingsByStadiumAndDate(
            @PathVariable Long stadiumId, 
            @PathVariable String date) {
        try {
            java.time.LocalDate bookingDate = java.time.LocalDate.parse(date);
            List<Booking> bookings = bookingService.getBookingsByStadiumIdAndDate(stadiumId, bookingDate);
            return ResponseEntity.ok(bookings);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Invalid date", "Date format should be yyyy-MM-dd"));
        }
    }

    /**
     * Manual cleanup endpoint to delete all declined bookings.
     * This can be triggered from the admin dashboard.
     */
    @DeleteMapping("/cleanup/declined")
    public ResponseEntity<Object> cleanupDeclinedBookings() {
        try {
            int deletedCount = cleanupScheduler.manualCleanupDeclinedBookings();
            return ResponseEntity.ok(createCleanupResponse("Cleanup completed successfully", deletedCount));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Cleanup failed", "Failed to cleanup declined bookings: " + e.getMessage()));
        }
    }

    // ===== QUEUE MANAGEMENT ENDPOINTS =====

    /**
     * Get user's queue entries
     */
    @GetMapping("/queue/user/{userId}")
    public ResponseEntity<Object> getUserQueueEntries(@PathVariable Long userId) {
        try {
            List<BookingQueue> queueEntries = bookingService.getUserQueueEntries(userId);
            return ResponseEntity.ok(queueEntries);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to get user queue entries: " + e.getMessage()));
        }
    }

    /**
     * Get all queue entries for a stadium and date
     */
    @GetMapping("/queue/stadium/{stadiumId}/date/{date}")
    public ResponseEntity<Object> getQueueByStadiumAndDate(
            @PathVariable Long stadiumId,
            @PathVariable String date) {
        try {
            java.time.LocalDate bookingDate = java.time.LocalDate.parse(date);
            List<BookingQueue> queue = bookingService.getQueueByStadiumIdAndDate(stadiumId, bookingDate);
            return ResponseEntity.ok(queue);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Invalid date", "Date format should be yyyy-MM-dd"));
        }
    }

    /**
     * Get queue for a specific time slot
     */
    @GetMapping("/queue/stadium/{stadiumId}/date/{date}/startTime/{startTime}/endTime/{endTime}")
    public ResponseEntity<Object> getQueueForTimeSlot(
            @PathVariable Long stadiumId,
            @PathVariable String date,
            @PathVariable String startTime,
            @PathVariable String endTime) {
        try {
            java.time.LocalDate bookingDate = java.time.LocalDate.parse(date);
            java.time.LocalTime start = java.time.LocalTime.parse(startTime);
            java.time.LocalTime end = java.time.LocalTime.parse(endTime);
            
            List<BookingQueue> queue = bookingService.getQueueForTimeSlot(stadiumId, bookingDate, start, end);
            return ResponseEntity.ok(queue);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Invalid parameters", 
                "Date format should be yyyy-MM-dd, Time format should be HH:mm"));
        }
    }

    /**
     * Cancel queue entry
     */
    @DeleteMapping("/queue/{queueId}")
    public ResponseEntity<Object> cancelQueueEntry(@PathVariable Long queueId) {
        try {
            bookingService.cancelQueueEntry(queueId);
            return ResponseEntity.ok(createSuccessResponse("Queue entry cancelled successfully"));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(createErrorResponse("Internal server error", "Failed to cancel queue entry: " + e.getMessage()));
        }
    }

    
    /**
     * Get queue count for a time slot
     */
    @GetMapping("/queue/count/stadium/{stadiumId}/date/{date}/startTime/{startTime}/endTime/{endTime}")
    public ResponseEntity<Object> getQueueCount(
            @PathVariable Long stadiumId,
            @PathVariable String date,
            @PathVariable String startTime,
            @PathVariable String endTime) {
        try {
            java.time.LocalDate bookingDate = java.time.LocalDate.parse(date);
            java.time.LocalTime start = java.time.LocalTime.parse(startTime);
            java.time.LocalTime end = java.time.LocalTime.parse(endTime);
            
            int count = bookingService.getQueueCount(stadiumId, bookingDate, start, end);
            return ResponseEntity.ok(createQueueCountResponse(count));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(createErrorResponse("Invalid parameters", 
                "Date format should be yyyy-MM-dd, Time format should be HH:mm"));
        }
    }

    private ErrorResponse createErrorResponse(String error, String message) {
        return new ErrorResponse(error, message);
    }

    private SuccessResponse createSuccessResponse(String message) {
        return new SuccessResponse(message);
    }

    private CleanupResponse createCleanupResponse(String message, int deletedCount) {
        return new CleanupResponse(message, deletedCount);
    }

    private QueueCountResponse createQueueCountResponse(int queueCount) {
        return new QueueCountResponse(queueCount);
    }

    public static class ErrorResponse {
        private String error;
        private String message;

        public ErrorResponse(String error, String message) {
            this.error = error;
            this.message = message;
        }

        public String getError() {
            return error;
        }

        public void setError(String error) {
            this.error = error;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    public static class SuccessResponse {
        private String message;

        public SuccessResponse(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    public static class CleanupResponse {
        private String message;
        private int deletedCount;

        public CleanupResponse(String message, int deletedCount) {
            this.message = message;
            this.deletedCount = deletedCount;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public int getDeletedCount() {
            return deletedCount;
        }

        public void setDeletedCount(int deletedCount) {
            this.deletedCount = deletedCount;
        }
    }

    public static class QueueCountResponse {
        private int queueCount;

        public QueueCountResponse(int queueCount) {
            this.queueCount = queueCount;
        }

        public int getQueueCount() {
            return queueCount;
        }

        public void setQueueCount(int queueCount) {
            this.queueCount = queueCount;
        }
    }
}
