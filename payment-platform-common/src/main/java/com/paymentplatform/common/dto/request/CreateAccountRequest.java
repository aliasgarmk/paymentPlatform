package com.paymentplatform.common.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAccountRequest {
    @NotNull(message = "Owner ID is required")
    private UUID ownerId;

    @NotBlank(message = "Owner name is required")
    private String ownerName;

    @NotBlank(message = "Currency is required")
    private String currency;
}
