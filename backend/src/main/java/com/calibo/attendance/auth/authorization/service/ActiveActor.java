package com.calibo.attendance.auth.authorization.service;

import com.calibo.attendance.common.exception.UnauthorizedException;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

public final class ActiveActor {
    private ActiveActor() {}

    public static User require(AuthorizationService authorization, UserRepository users) {
        return users.findById(authorization.getCurrentUser().userId())
                .filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException("Active user required"));
    }
}
