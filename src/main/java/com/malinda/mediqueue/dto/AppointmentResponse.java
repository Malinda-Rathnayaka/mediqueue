package com.malinda.mediqueue.dto;

import com.malinda.mediqueue.enums.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record AppointmentResponse(
        Long id,
        String patientName,
        String doctorName,
        String specialization,
        LocalDate scheduleDate,
        Integer tokenNumber,
        Integer currentServingToken,
        AppointmentStatus status,
        LocalDateTime bookedAt
) {}