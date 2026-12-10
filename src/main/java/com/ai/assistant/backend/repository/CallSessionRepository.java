package com.ai.assistant.backend.repository;

import com.ai.assistant.backend.domain.entity.CallSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CallSessionRepository extends JpaRepository<CallSession, UUID> {

    Optional<CallSession> findBySessionToken(String sessionToken);

    List<CallSession> findByTenantIdOrderByCreatedAtDesc(UUID tenantId);
}
