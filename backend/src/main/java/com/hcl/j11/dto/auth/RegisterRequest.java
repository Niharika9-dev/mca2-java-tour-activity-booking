package com.hcl.j11.dto.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hcl.j11.entity.enums.UserRole;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Angular `RegisterRequest`: { fullName, email, phone, password, role }.
 * The Angular form sends phone as "+91XXXXXXXXXX"; "+91 XXXXX XXXXX" is accepted too.
 * Self-registration as ADMIN is rejected.
 */
public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 3, max = 100, message = "Name must be 3-100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email")
        @Size(max = 150)
        String email,

        @NotBlank(message = "Mobile number is required")
        @Pattern(regexp = "^\\+91\\s?[6-9]\\d{4}\\s?\\d{5}$",
                 message = "Enter a valid 10-digit Indian mobile number with +91")
        String phone,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
        String password,

        @NotNull(message = "Role is required")
        UserRole role) {

    @JsonIgnore
    @AssertTrue(message = "You can only register as TRAVELER or OPERATOR")
    public boolean isSelfRegistrableRole() {
        return role == null || role == UserRole.TRAVELER || role == UserRole.OPERATOR;
    }
}
