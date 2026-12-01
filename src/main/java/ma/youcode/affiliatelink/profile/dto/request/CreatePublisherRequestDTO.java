package ma.youcode.affiliatelink.profile.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import ma.youcode.affiliatelink.common.enums.Niche;
import ma.youcode.affiliatelink.profile.model.enums.Role;

public record CreatePublisherRequestDTO(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name must not exceed 100 characters")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name must not exceed 100 characters")
        String lastName,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password,

        @NotBlank(message = "Password confirmation is required")
        @JsonProperty("confirm_password")
        String confirmPassword,

        @NotNull(message = "Role is required")
        Role role,

        @NotNull(message = "Niche is required")
        Niche niche,

        @NotBlank(message = "Bio is required")
        @Size(max = 500, message = "Bio must not exceed 500 characters")
        String bio,

        @NotBlank(message = "Country is required")
        @Size(max = 100, message = "Country must not exceed 100 characters")
        String country
) {
        @AssertTrue(message = "Passwords do not match")
        public boolean isPasswordConfirmed() {
                return password == null || password.equals(confirmPassword);
        }

        @AssertTrue(message = "Role must be ADVERTISER or PUBLISHER")
        public boolean isRoleAllowedForRegistration() {
                return role == null ||
                        role == Role.ADVERTISER ||
                        role == Role.PUBLISHER;
        }
}
