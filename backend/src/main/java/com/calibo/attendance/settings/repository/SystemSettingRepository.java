package com.calibo.attendance.settings.repository;

import com.calibo.attendance.settings.entity.SystemSetting;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SystemSettingRepository
        extends JpaRepository<SystemSetting, String> {

    List<SystemSetting> findAllByOrderBySettingKeyAsc();

    List<SystemSetting> findBySettingKeyIn(
            Collection<String> settingKeys
    );

    List<SystemSetting>
    findBySettingKeyStartingWithOrderBySettingKeyAsc(
            String prefix
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM SystemSetting s
            WHERE s.settingKey = :settingKey
            """)
    Optional<SystemSetting> findByKeyForUpdate(
            @Param("settingKey") String settingKey
    );
}