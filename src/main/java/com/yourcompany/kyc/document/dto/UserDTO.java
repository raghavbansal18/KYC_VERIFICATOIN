package com.yourcompany.kyc.document.dto;

import com.yourcompany.kyc.document.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for creating/updating users
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDTO {

    private Long id;

    @NotBlank(message = "Name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    @Pattern(regexp = "^[a-zA-Z\\s]+$", message = "Name can only contain letters and spaces")
    private String name;

    @Email(message = "Invalid email format")
    @NotBlank(message = "Email is required")
    @Size(max = 255, message = "Email cannot exceed 255 characters")
    private String email;

    @Pattern(regexp = "^[1-9]\\d{9}$", message = "Invalid mobile number - must be 10 digits starting with non-zero")
    @NotBlank(message = "Mobile is required")
    private String mobile;

    @NotNull(message = "Role is required")
    private Role role;

    @Size(max = 255, message = "Auth profile ID cannot exceed 255 characters")
    private String authProfileId;
}
