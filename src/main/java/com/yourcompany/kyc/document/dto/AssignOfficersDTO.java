package com.yourcompany.kyc.document.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for assigning/reassigning both officers to a verification
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignOfficersDTO {

    @NotNull(message = "First officer ID is required - specify the first verification officer (Maker) who will perform initial review")
    private Long firstOfficerId;

    @NotNull(message = "Second officer ID is required - specify the second verification officer (Checker) who will perform final approval. Must be different from first officer")
    private Long secondOfficerId;
}
