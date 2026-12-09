package com.vyuh.platformadmin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlatformModuleRepository
        extends JpaRepository<PlatformModule, String> {

    List<PlatformModule> findAllByOrderByDisplayOrderAscNameAsc();

    long countByEnabledTrue();
}
