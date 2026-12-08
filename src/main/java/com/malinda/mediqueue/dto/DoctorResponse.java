package com.malinda.mediqueue.dto;

import java.math.BigDecimal;

public record DoctorResponse(
        Long id,
        String fullName,
        String email,
        String specialization,
        String slmcRegNo,
        BigDecimal consultationFee,
        Integer maxPatientsPerSession
) {}