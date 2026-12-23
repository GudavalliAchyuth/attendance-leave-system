package com.calibo.attendance.user.dto;
import jakarta.validation.constraints.*;
public record ProfileEmailVerifyRequest(@NotBlank @Email @Size(max=255) String email,
 @NotBlank @Pattern(regexp="[0-9]{6}") String code) {
 @Override public String toString(){return "ProfileEmailVerifyRequest[redacted]";}
}
