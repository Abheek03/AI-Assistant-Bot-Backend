package com.ai.assistant.backend.repository;

import com.ai.assistant.backend.domain.entity.AvailabilitySlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, UUID> {

    List<AvailabilitySlot> findByTenantIdAndSlotDateOrderByStartTimeAsc(UUID tenantId, LocalDate slotDate);

    Optional<AvailabilitySlot> findByTenantIdAndSlotDateAndStartTime(UUID tenantId, LocalDate slotDate, LocalTime startTime);

    @Query("SELECT s FROM AvailabilitySlot s WHERE s.tenantId = :tenantId AND s.slotDate = :slotDate " +
           "AND s.isBlocked = false AND (s.totalCapacity - s.bookedCount) >= :requiredSeats ORDER BY s.startTime ASC")
    List<AvailabilitySlot> findAvailableSlots(
            @Param("tenantId") UUID tenantId,
            @Param("slotDate") LocalDate slotDate,
            @Param("requiredSeats") int requiredSeats
    );
}
