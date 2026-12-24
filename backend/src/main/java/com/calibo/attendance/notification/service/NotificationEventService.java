
package com.calibo.attendance.notification.service;

import com.calibo.attendance.common.enums.NotificationType;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.assignment.repository.TrainerBatchRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import com.calibo.attendance.auth.service.AlertMail;
import java.util.HashSet;
import java.util.Set;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class NotificationEventService {

    private final NotificationService notificationService;
    private final LearnerBatchRepository learnerBatchRepository;
    private final TrainerBatchRepository trainerBatchRepository;
    private final SystemSettingsReader settingsReader;
    private final EntityManager entityManager;
    private final AlertMail alerts;

    public NotificationEventService(
            NotificationService notificationService,
            LearnerBatchRepository learnerBatchRepository,
            TrainerBatchRepository trainerBatchRepository,
            SystemSettingsReader settingsReader,
            EntityManager entityManager, AlertMail alerts) {
        this.alerts = alerts;

        this.notificationService = notificationService;
        this.learnerBatchRepository = learnerBatchRepository;
        this.trainerBatchRepository = trainerBatchRepository;
        this.settingsReader = settingsReader;
        this.entityManager = entityManager;
    }

    public void onLeaveSubmitted(
            LeaveApplication application) {

        if (!settingsReader.isNotificationsEnabled()) {
            return;
        }

        Set<Long> recipients = new HashSet<>();

        Long learnerId =
                application.getLearner().getId();

        String learnerName =
                application.getLearner()
                        .getUser()
                        .getFullName();

        entityManager.createQuery("""
                SELECT u.id FROM User u
                WHERE u.role = :role
                AND u.active = true
                """, Long.class)
                .setParameter("role", Role.ADMIN)
                .getResultList()
                .forEach(recipients::add);

        if (settingsReader.isTrainerApprovalEnabled()) {

            var today = settingsReader.today();

            learnerBatchRepository
                    .findAssignmentOnDate(learnerId, today)
                    .ifPresent(assignment -> {

                        trainerBatchRepository
                                .findBatchTrainersOnDate(
                                        assignment.getBatch().getId(),
                                        today)
                                .forEach(trainerAssignment ->

                                        recipients.add(
                                                trainerAssignment
                                                        .getTrainer()
                                                        .getUser()
                                                        .getId()));
                    });
        }

        for (Long recipient : recipients) {

            notificationService.sendNotification(
                    recipient,
                    "New leave application",
                    learnerName
                            + " submitted a leave application from "
                            + application.getFromDate()
                            + " to "
                            + application.getToDate(),
                    NotificationType.LEAVE);
        }

        notificationService.sendNotification(
                application.getLearner().getUser().getId(),
                "Leave application submitted",
                "Your leave application is pending review.",
                NotificationType.LEAVE);
    }

    public void onLeaveDecision(
            LeaveApplication application) {

        notificationService.sendNotification(
                application.getLearner().getUser().getId(),
                application.isApproved() ? "Leave approved" : "Leave rejected",
                "Your leave application from "
                        + application.getFromDate()
                        + " to "
                        + application.getToDate()
                        + " is "
                        + application.getStatus().name()
                        + ".",
                NotificationType.LEAVE);
        if (settingsReader.isNotificationsEnabled()) {
            alerts.decision(application, settingsReader.today());
        }
    }

    public void onLeaveCancelled(
            LeaveApplication application) {

        notificationService.sendNotification(
                application.getLearner().getUser().getId(),
                "Leave application cancelled",
                "Your leave application from "
                        + application.getFromDate()
                        + " to "
                        + application.getToDate()
                        + " has been cancelled.",
                NotificationType.LEAVE);
    }

    public void onAttendanceMarked(
            Attendance attendance) {

        notificationService.sendNotification(
                attendance.getLearner().getUser().getId(),
                "Attendance recorded",
                "Your attendance for "
                        + attendance.getAttendanceDate()
                        + " is "
                        + attendance.getStatus().name()
                        + ".",
                NotificationType.ATTENDANCE);
    }

    public void onAttendanceCorrected(
            Attendance attendance) {

        notificationService.sendNotification(
                attendance.getLearner().getUser().getId(),
                "Attendance corrected",
                "Your attendance for "
                        + attendance.getAttendanceDate()
                        + " has been updated to "
                        + attendance.getStatus().name()
                        + ".",
                NotificationType.ATTENDANCE);
    }

    public void onBatchAssigned(
            User user,
            String batchName) {

        notificationService.sendNotification(
                user.getId(),
                "Batch assignment",
                "You have been assigned to " + batchName + ".",
                NotificationType.BATCH);
    }

    public void onBatchScheduleChanged(Long batchId, String batchName,
            java.time.LocalDate oldEnd, java.time.LocalDate newEnd) {
        if (!settingsReader.isNotificationsEnabled()) return;
        Set<Long> recipients = new HashSet<>();
        var today = settingsReader.today();
        for (String entity : java.util.List.of("LearnerBatch", "TrainerBatch")) {
            String member = entity.equals("LearnerBatch") ? "learner" : "trainer";
            recipients.addAll(entityManager.createQuery(
                    "select distinct a." + member + ".user.id from " + entity
                    + " a where a.batch.id = :batchId and (a.assignedTo is null or a.assignedTo >= :today)",
                    Long.class).setParameter("batchId", batchId)
                    .setParameter("today", today).getResultList());
        }
        for (Long recipient : recipients) {
            notificationService.sendNotification(recipient, "Batch schedule updated",
                    batchName + " end date changed from " + oldEnd + " to " + newEnd
                    + ". Your assignment dates have not changed.", NotificationType.BATCH);
        }
    }

    public void onAssignmentExtended(User user, String batchName,
            java.time.LocalDate oldEnd, java.time.LocalDate newEnd) {
        notificationService.sendNotification(user.getId(), "Assignment extended",
                "Your assignment to " + batchName + " was extended from " + oldEnd
                + " to " + newEnd + ".", NotificationType.BATCH);
    }

    public void onAccountCreated(User user) {

        notificationService.sendNotification(
                user.getId(),
                "Welcome to Calibo AI Academy",
                "Your account has been created successfully.",
                NotificationType.ACCOUNT);
    }
}
