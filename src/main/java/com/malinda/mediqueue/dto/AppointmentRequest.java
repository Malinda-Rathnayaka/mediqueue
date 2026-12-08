package com.malinda.mediqueue.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AppointmentRequest(
        @NotNull(message = "Schedule ID is required")
        Long scheduleId,

        @Size(max = 500, message = "Symptoms note cannot exceed 500 characters")
        String symptomsNote
) {}