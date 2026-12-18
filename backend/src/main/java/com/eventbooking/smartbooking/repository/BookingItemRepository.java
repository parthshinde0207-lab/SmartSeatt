package com.eventbooking.smartbooking.repository;

import com.eventbooking.smartbooking.entity.BookingItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingItemRepository extends JpaRepository<BookingItem, Long> {
}
