package tn.stadna.project.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.stadna.project.services.BookingService;

@Component
public class BookingCleanupScheduler {

    private static final Logger logger = LoggerFactory.getLogger(BookingCleanupScheduler.class);

    @Autowired
    private BookingService bookingService;

    /**
     * Automatically deletes PENDING bookings that are older than 1 hour.
     * Runs every minute to ensure timely promotion of waitlisted users.
     */
    @Scheduled(fixedRate = 60000)
    public void cleanupExpiredBookings() {
        logger.info("Checking for expired PENDING bookings...");
        try {
            bookingService.cleanupExpiredBookings();
        } catch (Exception e) {
            logger.error("Error during automatic cleanup of expired bookings", e);
        }
    }

    /**
     * Automatically deletes all declined bookings every 24 hours.
     * Scheduled to run at 2:00 AM every day.
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void autoCleanupDeclinedBookings() {
        logger.info("Starting automatic cleanup of declined bookings...");
        
        try {
            int deletedCount = bookingService.deleteDeclinedBookings();
            logger.info("Automatic cleanup completed. Deleted {} declined bookings.", deletedCount);
        } catch (Exception e) {
            logger.error("Error during automatic cleanup of declined bookings", e);
        }
    }

    /**
     * Manual cleanup method that can be triggered from the admin dashboard.
     * This method can be called programmatically.
     */
    public int manualCleanupDeclinedBookings() {
        logger.info("Starting manual cleanup of declined bookings...");
        
        try {
            int deletedCount = bookingService.deleteDeclinedBookings();
            logger.info("Manual cleanup completed. Deleted {} declined bookings.", deletedCount);
            return deletedCount;
        } catch (Exception e) {
            logger.error("Error during manual cleanup of declined bookings", e);
            throw new RuntimeException("Failed to cleanup declined bookings: " + e.getMessage(), e);
        }
    }
}
