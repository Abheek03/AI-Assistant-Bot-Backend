package com.ai.assistant.backend.repository;

import com.ai.assistant.backend.domain.entity.Representative;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RepresentativeRepository extends JpaRepository<Representative, UUID> {

    List<Representative> findByTenantId(UUID tenantId);

    Optional<Representative> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Representative> findByTenantIdAndEmail(UUID tenantId, String email);

    List<Representative> findByTenantIdAndStatus(UUID tenantId, Representative.RepresentativeStatus status);

    @Query("SELECT r FROM Representative r WHERE r.tenantId = :tenantId AND (r.status = 'AVAILABLE' OR (r.status = 'BUSY' AND r.activeHandoffCount < r.maxConcurrentChats)) ORDER BY r.activeHandoffCount ASC")
    List<Representative> findAvailableRepresentatives(@Param("tenantId") UUID tenantId);
}
