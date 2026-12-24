package com.lms.userrole.repository;

import com.lms.userrole.entity.ApiTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApiTokenRepository extends JpaRepository<ApiTokenEntity, Long> {
    Optional<ApiTokenEntity> findByTokenHash(String tokenHash);
}
