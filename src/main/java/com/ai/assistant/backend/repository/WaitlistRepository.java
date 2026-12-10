package com.ai.assistant.backend.repository;

import com.ai.assistant.backend.domain.entity.Waitlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface WaitlistRepository extends JpaRepository<Waitlist, UUID> {

    List<Waitlist> findByTenantIdAndRequestedDateAndStatusOrderByCreatedAtAsc(
            UUID tenantId,
            LocalDate requestedDate,
            Waitlist.WaitlistStatus status
    );

    List<Waitlist> findByTenantIdAndStatusOrderByRequestedDateAscRequestedTimeAsc(
            UUID tenantId,
            Waitlist.WaitlistStatus status
    );
}
