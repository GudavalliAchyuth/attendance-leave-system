package com.calibo.attendance.learner.repository;

import com.calibo.attendance.learner.entity.Learner;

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
public interface LearnerRepository
        extends JpaRepository<Learner, Long> {

    Optional<Learner> findByUser_Id(Long userId);

    Optional<Learner> findByLearnerCode(String learnerCode);

    boolean existsByUser_Id(Long userId);

    boolean existsByLearnerCode(String learnerCode);

    boolean existsByLearnerCodeAndIdNot(
            String learnerCode,
            Long id
    );

    Page<Learner> findByUser_Active(
            boolean active,
            Pageable pageable
    );

    long countByUser_Active(boolean active);

    @Query("""
            SELECT l
            FROM Learner l
            JOIN l.user u
            WHERE (:active IS NULL OR u.active = :active)
              AND (
                    :keyword = ''
                    OR LOCATE(LOWER(:keyword), LOWER(u.fullName)) > 0
                    OR LOCATE(LOWER(:keyword), LOWER(u.username)) > 0
                    OR LOCATE(LOWER(:keyword), LOWER(u.email)) > 0
                    OR LOCATE(LOWER(:keyword), LOWER(l.learnerCode)) > 0
                    OR LOCATE(
                        LOWER(:keyword),
                        LOWER(COALESCE(l.institution, ''))
                    ) > 0
              )
            """)
    Page<Learner> searchLearners(
            @Param("keyword") String keyword,
            @Param("active") Boolean active,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT l
            FROM Learner l
            WHERE l.id = :id
            """)
    Optional<Learner> findByIdForUpdate(
            @Param("id") Long id
    );

    java.util.List<Learner> findByLearnerCodeIn(java.util.Collection<String> codes);
}
