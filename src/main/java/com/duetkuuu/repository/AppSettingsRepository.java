package com.duetkuuu.repository;

import com.duetkuuu.entity.AppSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppSettingsRepository extends JpaRepository<AppSettings, Long> {
    Optional<AppSettings> findTopByOrderByIdAsc();
}
