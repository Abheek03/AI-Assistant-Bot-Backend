package com.ai.assistant.backend.repository;

import com.ai.assistant.backend.domain.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    List<Reservation> findByTenantIdAndReservationDateOrderByReservationTimeAsc(UUID tenantId, LocalDate date);

    Optional<Reservation> findByTenantIdAndConfirmationCode(UUID tenantId, String confirmationCode);

    List<Reservation> findByTenantIdAndCustomerPhoneOrderByReservationDateDesc(UUID tenantId, String customerPhone);

    List<Reservation> findByTenantIdOrderByReservationDateDescReservationTimeDesc(UUID tenantId);
}
