package com.ai.assistant.backend.repository;

import com.ai.assistant.backend.domain.entity.BusinessConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BusinessConfigRepository extends JpaRepository<BusinessConfig, UUID> {
    Optional<BusinessConfig> findByTenantId(UUID tenantId);
}
