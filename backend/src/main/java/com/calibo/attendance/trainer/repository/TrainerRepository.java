package com.calibo.attendance.trainer.repository;

import com.calibo.attendance.trainer.entity.Trainer;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TrainerRepository
        extends JpaRepository<Trainer, Long> {

    Optional<Trainer> findByUser_Id(Long userId);

    Optional<Trainer> findByTrainerCode(String trainerCode);

    boolean existsByUser_Id(Long userId);

    boolean existsByTrainerCode(String trainerCode);

    boolean existsByTrainerCodeAndIdNot(
            String trainerCode,
            Long id
    );

    Page<Trainer> findByUser_Active(
            boolean active,
            Pageable pageable
    );

    long countByUser_Active(boolean active);

    @Query("""
            SELECT t
            FROM Trainer t
            JOIN t.user u
            WHERE (:active IS NULL OR u.active = :active)
              AND (
                    :keyword = ''
                    OR LOCATE(LOWER(:keyword), LOWER(u.fullName)) > 0
                    OR LOCATE(LOWER(:keyword), LOWER(u.username)) > 0
                    OR LOCATE(LOWER(:keyword), LOWER(u.email)) > 0
                    OR LOCATE(LOWER(:keyword), LOWER(t.trainerCode)) > 0
                    OR LOCATE(
                        LOWER(:keyword),
                        LOWER(COALESCE(t.specialization, ''))
                    ) > 0
              )
            """)
    Page<Trainer> searchTrainers(
            @Param("keyword") String keyword,
            @Param("active") Boolean active,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t
            FROM Trainer t
            WHERE t.id = :id
            """)
    Optional<Trainer> findByIdForUpdate(
            @Param("id") Long id
    );
}