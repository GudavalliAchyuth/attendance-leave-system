
package com.calibo.attendance.integration;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class DataIntegrityConcurrencyTest {

    @Autowired
    DataSource dataSource;

    long admin, learnerUser, trainerUser;
    long learner, trainer, batch, otherBatch;

    String key = UUID.randomUUID().toString();

    long insert(Connection c, String sql, Object... args)
            throws SQLException {

        try (var p = c.prepareStatement(sql + " RETURNING id")) {

            for (int i = 0; i < args.length; i++) {
                p.setObject(i + 1, args[i]);
            }

            try (var r = p.executeQuery()) {
                assertTrue(r.next());
                return r.getLong(1);
            }
        }
    }

    void execute(Connection c, String sql, Object... args)
            throws SQLException {

        try (var p = c.prepareStatement(sql)) {

            for (int i = 0; i < args.length; i++) {
                p.setObject(i + 1, args[i]);
            }

            p.executeUpdate();
        }
    }

    long user(Connection c, String role) throws SQLException {

        return insert(
                c,
                """
                INSERT INTO users(
                    username, email, password_hash, full_name, role
                ) VALUES (?, ?, ?, ?, ?)
                """,
                key + role,
                key + role + "@academy.invalid.local",
                "test-only-hash",
                "Concurrency fixture",
                role
        );
    }

    @BeforeEach
    void setup() throws SQLException {

        try (var c = dataSource.getConnection()) {

            assertEquals("attendance_test_db", c.getCatalog());

            admin = user(c, "ADMIN");
            learnerUser = user(c, "LEARNER");
            trainerUser = user(c, "TRAINER");

            learner = insert(
                    c,
                    """
                    INSERT INTO learners(
                        user_id, learner_code, enrollment_date
                    ) VALUES (?, ?, DATE '2026-01-01')
                    """,
                    learnerUser,
                    key
            );

            trainer = insert(
                    c,
                    """
                    INSERT INTO trainers(user_id, trainer_code)
                    VALUES (?, ?)
                    """,
                    trainerUser,
                    key
            );

            batch = makeBatch(c, key + "a");
            otherBatch = makeBatch(c, key + "b");
        }
    }

    long makeBatch(Connection c, String code)
            throws SQLException {

        return insert(
                c,
                """
                INSERT INTO batches(
                    batch_code,
                    batch_name,
                    course_name,
                    start_date,
                    end_date,
                    created_by
                )
                VALUES (
                    ?,
                    'Concurrency',
                    'Test',
                    DATE '2026-01-01',
                    DATE '2026-12-31',
                    ?
                )
                """,
                code,
                admin
        );
    }

    @AfterEach
    void cleanup() throws SQLException {

        try (var c = dataSource.getConnection()) {

            assertEquals("attendance_test_db", c.getCatalog());

            execute(
                    c,
                    """
                    DELETE FROM leave_approvals
                    WHERE leave_application_id IN (
                        SELECT id
                        FROM leave_applications
                        WHERE learner_id = ?
                    )
                    """,
                    learner
            );

            execute(
                    c,
                    "DELETE FROM attendance WHERE learner_id = ?",
                    learner
            );

            execute(
                    c,
                    "DELETE FROM leave_applications WHERE learner_id = ?",
                    learner
            );

            execute(
                    c,
                    "DELETE FROM learner_batches WHERE learner_id = ?",
                    learner
            );

            execute(
                    c,
                    "DELETE FROM trainer_batches WHERE trainer_id = ?",
                    trainer
            );

            execute(
                    c,
                    "DELETE FROM batches WHERE id IN (?, ?)",
                    batch,
                    otherBatch
            );

            execute(
                    c,
                    "DELETE FROM learners WHERE id = ?",
                    learner
            );

            execute(
                    c,
                    "DELETE FROM trainers WHERE id = ?",
                    trainer
            );

            execute(
                    c,
                    "DELETE FROM users WHERE id IN (?, ?, ?)",
                    admin,
                    learnerUser,
                    trainerUser
            );
        }
    }

    record Write(String sql, Object... args) {}

    // Execute concurrent database transactions.

    String run(Write w, CyclicBarrier gate) throws Exception {

        try (var c = dataSource.getConnection()) {

            c.setAutoCommit(false);

            try {

                execute(c, "SET LOCAL statement_timeout = '10s'");

                gate.await(10, TimeUnit.SECONDS);

                execute(c, w.sql(), w.args());

                c.commit();

                return "OK";

            } catch (SQLException e) {

                c.rollback();

                return e.getSQLState();
            }
        }
    }

    // Retry a transaction aborted by PostgreSQL deadlock detection.

    String retryAfterDeadlock(Write w) throws SQLException {

        try (var c = dataSource.getConnection()) {

            c.setAutoCommit(false);

            try {

                execute(c, "SET LOCAL statement_timeout = '10s'");

                execute(c, w.sql(), w.args());

                c.commit();

                return "OK";

            } catch (SQLException e) {

                c.rollback();

                return e.getSQLState();
            }
        }
    }

    // Run two concurrent operations and verify their results.

    void race(Write a, Write b, String expected) throws Exception {

        var gate = new CyclicBarrier(2);

        var pool = Executors.newFixedThreadPool(2);

        try {

            var x = pool.submit(() -> run(a, gate));
            var y = pool.submit(() -> run(b, gate));

            String first = x.get(20, TimeUnit.SECONDS);
            String second = y.get(20, TimeUnit.SECONDS);

            // Retry exclusion-constraint deadlocks only after
            // both original transactions have finished.

            if ("23P01".equals(expected)) {

                if ("40P01".equals(first)) {
                    first = retryAfterDeadlock(a);
                }

                if ("40P01".equals(second)) {
                    second = retryAfterDeadlock(b);
                }
            }

            var results = java.util.List.of(first, second);

            assertTrue(
                    results.contains("OK"),
                    results.toString()
            );

            assertEquals(
                    expected.equals("OK") ? 2 : 1,
                    results.stream().filter("OK"::equals).count(),
                    results.toString()
            );

            assertTrue(
                    results.contains(expected),
                    results.toString()
            );

        } finally {

            pool.shutdownNow();

            assertTrue(
                    pool.awaitTermination(15, TimeUnit.SECONDS)
            );
        }
    }

    // Test 1 - Prevent duplicate attendance.

    @Test
    void duplicateAttendance() throws Exception {

        var w = new Write(
                """
                INSERT INTO attendance(
                    learner_id, batch_id, attendance_date
                ) VALUES (?, ?, DATE '2026-06-01')
                """,
                learner,
                batch
        );

        race(w, w, "23505");
    }

    // Test 2 - Prevent overlapping approved leave.

    @Test
    void overlappingApprovedLeave() throws Exception {

        var w = new Write(
                """
                INSERT INTO leave_applications(
                    learner_id,
                    leave_type,
                    from_date,
                    to_date,
                    reason,
                    status
                )
                VALUES (
                    ?,
                    'FULL_DAY',
                    DATE '2026-06-01',
                    DATE '2026-06-02',
                    'Test',
                    'APPROVED'
                )
                """,
                learner
        );

        race(w, w, "23P01");
    }

    // Test 3 - Prevent duplicate final leave decisions.

    @Test
    void duplicateFinalDecision() throws Exception {

        long leave;

        try (var c = dataSource.getConnection()) {

            leave = insert(
                    c,
                    """
                    INSERT INTO leave_applications(
                        learner_id,
                        leave_type,
                        from_date,
                        to_date,
                        reason
                    )
                    VALUES (
                        ?,
                        'FULL_DAY',
                        DATE '2026-06-01',
                        DATE '2026-06-02',
                        'Test'
                    )
                    """,
                    learner
            );
        }

        race(
                new Write(
                        """
                        INSERT INTO leave_approvals(
                            leave_application_id,
                            reviewed_by,
                            decision
                        ) VALUES (?, ?, 'APPROVED')
                        """,
                        leave,
                        admin
                ),
                new Write(
                        """
                        INSERT INTO leave_approvals(
                            leave_application_id,
                            reviewed_by,
                            decision
                        ) VALUES (?, ?, 'REJECTED')
                        """,
                        leave,
                        admin
                ),
                "23505"
        );
    }

    Write assignment(
            String table,
            String column,
            long person,
            long target,
            String start) {

        return new Write(
                "INSERT INTO " + table + "(" + column
                        + ", batch_id, assigned_from, assigned_to, assigned_by)"
                        + " VALUES (?, ?, CAST(? AS DATE), DATE '2026-06-30', ?)",
                person,
                target,
                start,
                admin
        );
    }

    // Test 4 - Prevent overlapping learner assignments.

    @Test
    void overlappingLearnerAssignments() throws Exception {

        race(
                assignment(
                        "learner_batches",
                        "learner_id",
                        learner,
                        batch,
                        "2026-06-01"
                ),
                assignment(
                        "learner_batches",
                        "learner_id",
                        learner,
                        otherBatch,
                        "2026-06-02"
                ),
                "23P01"
        );
    }

    // Test 5 - Prevent overlapping trainer assignments.

    @Test
    void overlappingTrainerAssignments() throws Exception {

        race(
                assignment(
                        "trainer_batches",
                        "trainer_id",
                        trainer,
                        batch,
                        "2026-06-01"
                ),
                assignment(
                        "trainer_batches",
                        "trainer_id",
                        trainer,
                        batch,
                        "2026-06-02"
                ),
                "23P01"
        );

        // Confirm only one assignment was committed.

        try (var c = dataSource.getConnection();
             var p = c.prepareStatement("""
                     SELECT COUNT(*)
                     FROM trainer_batches
                     WHERE trainer_id = ?
                       AND batch_id = ?
                     """)) {

            p.setLong(1, trainer);
            p.setLong(2, batch);

            try (var r = p.executeQuery()) {

                assertTrue(r.next());

                assertEquals(1L, r.getLong(1));
            }
        }
    }

    // Test 6 - Allow trainers to join different batches.

    @Test
    void trainerCanJoinDifferentBatches() throws Exception {

        race(
                assignment(
                        "trainer_batches",
                        "trainer_id",
                        trainer,
                        batch,
                        "2026-06-01"
                ),
                assignment(
                        "trainer_batches",
                        "trainer_id",
                        trainer,
                        otherBatch,
                        "2026-06-01"
                ),
                "OK"
        );
    }

    // Test 7 - Prevent duplicate usernames.

    @Test
    void concurrentDuplicateUsername() throws Exception {

        String username = key + "-shared";

        race(
                new Write(
                        "UPDATE users SET username = ? WHERE id = ?",
                        username,
                        learnerUser
                ),
                new Write(
                        "UPDATE users SET username = ? WHERE id = ?",
                        username.toUpperCase(java.util.Locale.ROOT),
                        trainerUser
                ),
                "23505"
        );
    }

    // Test 8 - Prevent duplicate email addresses.

    @Test
    void concurrentDuplicateEmail() throws Exception {

        String email = key + "@academy.invalid.local";

        race(
                new Write(
                        "UPDATE users SET email = ? WHERE id = ?",
                        email,
                        learnerUser
                ),
                new Write(
                        "UPDATE users SET email = ? WHERE id = ?",
                        email.toUpperCase(java.util.Locale.ROOT),
                        trainerUser
                ),
                "23505"
        );
    }
}
