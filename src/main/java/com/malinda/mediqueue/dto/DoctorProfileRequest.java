package com.malinda.mediqueue.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record DoctorProfileRequest(
        @NotNull(message = "User ID is required")
        Long userId,

        @NotBlank(message = "Specialization is required")
        String specialization,

        @NotBlank(message = "SLMC Registration Number is required")
        String slmcRegNo,

        @NotNull(message = "Consultation fee is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Fee must be greater than zero")
        BigDecimal consultationFee,

        @NotNull(message = "Max patients per session is required")
        @Min(value = 1, message = "Must allow at least 1 patient")
        Integer maxPatientsPerSession
) {}