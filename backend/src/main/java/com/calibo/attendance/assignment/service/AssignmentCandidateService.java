package com.calibo.attendance.assignment.service;

import com.calibo.attendance.assignment.repository.AssignmentCandidateRepository;
import com.calibo.attendance.assignment.repository.AssignmentCandidateRepository.*;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AssignmentCandidateService {
    private final AuthorizationService auth;
    private final SystemSettingsReader settings;
    private final AssignmentCandidateRepository repository;

    public AssignmentCandidateService(AuthorizationService auth, SystemSettingsReader settings,
                                      AssignmentCandidateRepository repository) {
        this.auth = auth;
        this.settings = settings;
        this.repository = repository;
    }

    public record Candidate(Long id, String code, String fullName, LocalDate startDate,
                            boolean assigned, List<Match> assignments) {}

    public record Results(Profile role, Status status, LocalDate date, int page, int size,
                          long totalElements, long totalPages, List<Candidate> content) {}

    public Results search(String role, String keyword, String status,
                          LocalDate date, int page, int size) {
        auth.requireAdmin();
        auth.requirePermission(Permission.ASSIGNMENT_READ);
        auth.requirePermission(Permission.ASSIGNMENT_CREATE);
        auth.requirePermission(Permission.BATCH_READ);

        Profile profile;
        Status filter;
        try {
            profile = Profile.valueOf(normalize(role));
            filter = Status.valueOf(normalize(status));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Choose LEARNER or TRAINER and ALL, ASSIGNED or UNASSIGNED.");
        }
        auth.requirePermission(profile == Profile.LEARNER
                ? Permission.LEARNER_READ : Permission.TRAINER_READ);

        String term = keyword == null ? "" : keyword.strip();
        if (term.length() > 150 || term.indexOf(0) >= 0) {
            throw new BadRequestException("Enter a valid search term of up to 150 characters.");
        }
        if (page < 0 || size < 1 || size > 50 || (long) page * size > Integer.MAX_VALUE - size) {
            throw new BadRequestException("Use a valid page starting at 0 and a size from 1 to 50.");
        }

        LocalDate day = date == null ? settings.today() : date;
        var data = repository.find(profile, term, filter, day, page * size, size);
        var grouped = data.matches().stream().collect(Collectors.groupingBy(Match::profileId));
        var content = data.people().stream().map(person -> {
            var assignments = grouped.getOrDefault(person.id(), List.of());
            return new Candidate(person.id(), person.code(), person.fullName(),
                    person.startDate(), !assignments.isEmpty(), assignments);
        }).toList();
        return new Results(profile, filter, day, page, size, data.total(),
                Math.ceilDiv(data.total(), size), content);
    }

    private String normalize(String value) {
        return value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
    }
}
