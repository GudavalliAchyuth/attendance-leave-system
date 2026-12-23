package com.calibo.attendance.user.dto;
import jakarta.validation.constraints.*;
public record ProfileEmailChangeRequest(@NotBlank @Email @Size(max=255) String email,
 @NotBlank @Size(max=72) String currentPassword) {
 @Override public String toString(){return "ProfileEmailChangeRequest[redacted]";}
}
