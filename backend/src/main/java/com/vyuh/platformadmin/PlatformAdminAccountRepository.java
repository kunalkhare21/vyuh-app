package com.vyuh.platformadmin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlatformAdminAccountRepository
        extends JpaRepository<PlatformAdminAccount, Long> {

    boolean existsByEmail(String email);

    Optional<PlatformAdminAccount> findByEmail(String email);

    List<PlatformAdminAccount> findAllByOrderByCreatedAtAsc();
}
