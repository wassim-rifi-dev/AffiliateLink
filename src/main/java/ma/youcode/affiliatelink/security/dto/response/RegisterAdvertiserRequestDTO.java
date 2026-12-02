package ma.youcode.affiliatelink.security.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import ma.youcode.affiliatelink.profile.model.enums.Role;

public record RegisterAdvertiserRequestDTO(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 255, message = "Email must not exceed 255 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        String password,

        @NotBlank(message = "Password confirmation is required")
        @JsonProperty("confirm_password")
        String confirmPassword,

        @NotNull(message = "Role is required")
        Role role,

        @NotBlank(message = "Company name is required")
        @Size(min = 2, max = 150, message = "Company name must be between 2 and 150 characters")
        String companyName,

        @NotBlank(message = "Sector is required")
        @Size(max = 100, message = "Sector must not exceed 100 characters")
        String sector,

        @Size(max = 255, message = "Website must not exceed 255 characters")
        @Pattern(
                regexp = "^(https?://)?([\\w-]+\\.)+[\\w-]{2,}(/\\S*)?$",
                message = "Website must be a valid URL"
        )
        String website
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
