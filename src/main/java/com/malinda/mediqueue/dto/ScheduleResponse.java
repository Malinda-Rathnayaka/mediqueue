package com.malinda.mediqueue.dto;

import com.malinda.mediqueue.enums.ScheduleStatus;
import java.time.LocalDate;
import java.time.LocalTime;

public record ScheduleResponse(
        Long id,
        Long doctorId,
        String doctorName,
        String specialization,
        LocalDate scheduleDate,
        LocalTime startTime,
        LocalTime endTime,
        Integer currentBookedCount,
        Integer maxCapacity,
        Integer currentServingToken,
        ScheduleStatus status
) {}