
package com.calibo.attendance.auth.authorization.config;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.common.enums.Role;

import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.calibo.attendance.auth.authorization.model.Permission.*;

@Component
public final class RolePermissionConfiguration {

    private final Map<Role, Set<Permission>> rolePermissions;

    public RolePermissionConfiguration() {

        Map<Role, Set<Permission>> permissions =
                new EnumMap<>(Role.class);

        permissions.put(
                Role.ADMIN,
                createAdminPermissions()
        );

        permissions.put(
                Role.TRAINER,
                createTrainerPermissions()
        );

        permissions.put(
                Role.LEARNER,
                createLearnerPermissions()
        );

        this.rolePermissions = Map.copyOf(permissions);
    }

    private Set<Permission> createCommonPermissions() {

        return EnumSet.of(
                PROFILE_READ_OWN,
                PROFILE_UPDATE_OWN,
                PASSWORD_CHANGE_OWN,
                NOTIFICATION_READ_OWN,
                NOTIFICATION_UPDATE_OWN,
                HOLIDAY_READ,
                CHATBOT_ACCESS
        );
    }

    private Set<Permission> createAdminPermissions() {

        Set<Permission> permissions =
                createCommonPermissions();

        permissions.addAll(EnumSet.of(

                USER_CREATE,
                USER_READ,
                USER_UPDATE,
                USER_MANAGE_STATUS,

                LEARNER_CREATE,
                LEARNER_READ,
                LEARNER_UPDATE,

                TRAINER_CREATE,
                TRAINER_READ,
                TRAINER_UPDATE,

                BATCH_CREATE,
                BATCH_READ,
                BATCH_UPDATE,
                BATCH_MANAGE_STATUS,

                ASSIGNMENT_CREATE,
                ASSIGNMENT_READ,
                ASSIGNMENT_UPDATE,
                ASSIGNMENT_END,
                LEARNER_TRANSFER,

                ATTENDANCE_MARK,
                ATTENDANCE_READ_ALL,
                ATTENDANCE_CORRECT,
                ATTENDANCE_AUDIT_READ,

                LEAVE_READ_ALL,
                LEAVE_APPROVE,
                LEAVE_REJECT,

                HOLIDAY_CREATE,
                HOLIDAY_UPDATE,
                HOLIDAY_DELETE,

                SYSTEM_SETTING_READ,
                SYSTEM_SETTING_UPDATE,

                DASHBOARD_ADMIN_READ,

                REPORT_READ_ALL,
                REPORT_EXPORT
        ));

        return Set.copyOf(permissions);
    }

    private Set<Permission> createTrainerPermissions() {

        Set<Permission> permissions =
                createCommonPermissions();

        permissions.addAll(EnumSet.of(

                LEARNER_READ,
                BATCH_READ,
                ASSIGNMENT_READ,

                ATTENDANCE_MARK,
                ATTENDANCE_READ_ASSIGNED,
                ATTENDANCE_CORRECT,

                LEAVE_READ_ASSIGNED,
                LEAVE_APPROVE,
                LEAVE_REJECT,

                DASHBOARD_TRAINER_READ,

                REPORT_READ_ASSIGNED,
                REPORT_EXPORT
        ));

        return Set.copyOf(permissions);
    }

    private Set<Permission> createLearnerPermissions() {

        Set<Permission> permissions =
                createCommonPermissions();

        permissions.addAll(EnumSet.of(

                BATCH_READ,

                ATTENDANCE_READ_OWN,

                LEAVE_APPLY,
                LEAVE_READ_OWN,
                LEAVE_CANCEL_OWN,
                LEAVE_BALANCE_READ_OWN,

                DASHBOARD_LEARNER_READ,

                REPORT_READ_OWN,
                REPORT_EXPORT
        ));

        return Set.copyOf(permissions);
    }

    public Set<Permission> getPermissions(Role role) {

        if (role == null) {
            return Set.of();
        }

        return rolePermissions.getOrDefault(
                role,
                Set.of()
        );
    }

    public boolean hasPermission(
            Role role,
            Permission permission) {

        if (role == null || permission == null) {
            return false;
        }

        return getPermissions(role)
                .contains(permission);
    }
}
