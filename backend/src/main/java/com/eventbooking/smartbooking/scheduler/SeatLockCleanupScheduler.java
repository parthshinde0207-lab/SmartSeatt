package com.eventbooking.smartbooking.scheduler;

import com.eventbooking.smartbooking.service.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically releases seat holds that were never paid for within the hold window.
 */
@Component
public class SeatLockCleanupScheduler {

    private static final Logger log = LoggerFactory.getLogger(SeatLockCleanupScheduler.class);

    private final BookingService bookingService;

    public SeatLockCleanupScheduler(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedRateString = "${app.booking.cleanup-interval-ms:30000}")
    public void cleanupExpiredSeatLocks() {
        int released = bookingService.releaseExpiredLocks();
        if (released > 0) {
            log.info("Released {} expired seat lock(s)", released);
        }
    }
}
