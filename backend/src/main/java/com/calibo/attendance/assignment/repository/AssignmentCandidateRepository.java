package com.calibo.attendance.assignment.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public class AssignmentCandidateRepository {
    private final EntityManager em;

    public AssignmentCandidateRepository(EntityManager em) {
        this.em = em;
    }

    public enum Profile {
        LEARNER("Learner", "learner", "learnerCode", "enrollmentDate"),
        TRAINER("Trainer", "trainer", "trainerCode", "joiningDate");

        private final String entity, owner, code, start;

        Profile(String entity, String owner, String code, String start) {
            this.entity = entity;
            this.owner = owner;
            this.code = code;
            this.start = start;
        }
    }

    public enum Status { ALL, ASSIGNED, UNASSIGNED }

    public record Person(Long id, String code, String fullName, LocalDate startDate) {}
    public record Match(Long profileId, Long batchId, String batchCode, String batchName,
                        LocalDate assignedFrom, LocalDate assignedTo) {}
    public record PageData(long total, List<Person> people, List<Match> matches) {}

    private static final String ON_DATE = """
            a.assignedFrom <= :day AND (a.assignedTo IS NULL OR a.assignedTo >= :day)
            """;

    public PageData find(Profile profile, String keyword, Status status,
                         LocalDate date, int offset, int size) {
        // Only enum constants supply identifiers. LOCATE treats % and _ literally.
        String filter = """
                 FROM %s p JOIN p.user u
                 WHERE u.active = true
                """.formatted(profile.entity);
        if (!keyword.isEmpty()) {
            filter += """
                    AND (LOCATE(LOWER(:keyword), LOWER(u.fullName)) > 0
                      OR LOCATE(LOWER(:keyword), LOWER(u.username)) > 0
                      OR LOCATE(LOWER(:keyword), LOWER(u.email)) > 0
                      OR LOCATE(LOWER(:keyword), LOWER(p.%s)) > 0)
                    """.formatted(profile.code);
        }
        if (status != Status.ALL) {
            filter += """
                    AND %s EXISTS (SELECT a.id FROM %sBatch a
                        WHERE a.%s.id = p.id AND %s)
                    """.formatted(status == Status.UNASSIGNED ? "NOT" : "",
                                  profile.entity, profile.owner, ON_DATE);
        }

        long total = bind(em.createQuery("SELECT COUNT(p)" + filter, Long.class),
                keyword, status, date).getSingleResult();
        if (offset >= total) {
            return new PageData(total, List.of(), List.of());
        }

        String select = "SELECT p.id, p.%s, u.fullName, p.%s".formatted(profile.code, profile.start);
        var people = bind(em.createQuery(select + filter + " ORDER BY LOWER(u.fullName), p.id",
                Object[].class), keyword, status, date)
                .setFirstResult(offset).setMaxResults(size).getResultList().stream()
                .map(r -> new Person((Long) r[0], (String) r[1], (String) r[2], (LocalDate) r[3]))
                .toList();

        if (people.isEmpty() || status == Status.UNASSIGNED) {
            return new PageData(total, people, List.of());
        }
        // Fetch batches only for this page so trainers appear once even with multiple batches.
        String query = """
                SELECT a.%s.id, b.id, b.batchCode, b.batchName, a.assignedFrom, a.assignedTo
                FROM %sBatch a JOIN a.batch b
                WHERE a.%s.id IN :ids AND %s
                ORDER BY b.batchCode, a.id
                """.formatted(profile.owner, profile.entity, profile.owner, ON_DATE);
        var matches = em.createQuery(query, Object[].class)
                .setParameter("ids", people.stream().map(Person::id).toList())
                .setParameter("day", date).getResultList().stream()
                .map(r -> new Match((Long) r[0], (Long) r[1], (String) r[2],
                        (String) r[3], (LocalDate) r[4], (LocalDate) r[5]))
                .toList();
        return new PageData(total, people, matches);
    }

    private <T> TypedQuery<T> bind(TypedQuery<T> query, String keyword,
                                   Status status, LocalDate date) {
        if (!keyword.isEmpty()) query.setParameter("keyword", keyword);
        if (status != Status.ALL) query.setParameter("day", date);
        return query;
    }
}
