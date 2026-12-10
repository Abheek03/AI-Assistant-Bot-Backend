package com.ai.assistant.backend.repository;

import com.ai.assistant.backend.domain.entity.HandoffRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HandoffRequestRepository extends JpaRepository<HandoffRequest, UUID> {

    Optional<HandoffRequest> findBySessionToken(String sessionToken);

    Optional<HandoffRequest> findFirstBySessionTokenOrderByCreatedAtDesc(String sessionToken);

    List<HandoffRequest> findBySessionTokenOrderByCreatedAtDesc(String sessionToken);

    Optional<HandoffRequest> findByIdAndTenantId(UUID id, UUID tenantId);

    List<HandoffRequest> findByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    List<HandoffRequest> findByTenantIdAndStatusOrderByPriorityDescCreatedAtAsc(
            UUID tenantId, HandoffRequest.HandoffStatus status
    );

    List<HandoffRequest> findByTenantIdAndCustomerChoiceOrderByCreatedAtAsc(
            UUID tenantId, HandoffRequest.CustomerChoice customerChoice
    );

    @Query("SELECT COUNT(h) FROM HandoffRequest h WHERE h.tenantId = :tenantId AND h.status = 'PENDING' AND h.customerChoice = 'WAITING' AND h.createdAt < :createdAt")
    long countAheadInQueue(@Param("tenantId") UUID tenantId, @Param("createdAt") OffsetDateTime createdAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HandoffRequest h WHERE h.id = :id AND h.tenantId = :tenantId")
    Optional<HandoffRequest> findByIdForUpdate(@Param("id") UUID id, @Param("tenantId") UUID tenantId);
}
