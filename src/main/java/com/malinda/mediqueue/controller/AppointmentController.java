package com.malinda.mediqueue.controller;

import com.malinda.mediqueue.dto.AppointmentRequest;
import com.malinda.mediqueue.dto.AppointmentResponse;
import com.malinda.mediqueue.service.AppointmentQueueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentQueueService queueService;

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<AppointmentResponse> bookAppointment(
            Authentication authentication,
            @Valid @RequestBody AppointmentRequest request
    ) {
        return new ResponseEntity<>(
                queueService.bookAppointment(authentication.getName(), request),
                HttpStatus.CREATED
        );
    }

    @PatchMapping("/schedules/{scheduleId}/next-token")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<Object> callNextPatient(@PathVariable Long scheduleId) {
        return ResponseEntity.ok(queueService.callNextPatient(scheduleId));
    }

    @GetMapping("/schedules/{scheduleId}/live-status")
    public ResponseEntity<Object> getLiveQueueStatus(@PathVariable Long scheduleId) {
        return ResponseEntity.ok(queueService.getLiveQueueStatus(scheduleId));
    }
    @GetMapping("/my-appointments")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<AppointmentResponse>> getMyAppointments(Authentication authentication) {
        return ResponseEntity.ok(queueService.getMyAppointments(authentication.getName()));
    }

    @PatchMapping("/{appointmentId}/cancel")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<AppointmentResponse> cancelAppointment(
            Authentication authentication,
            @PathVariable Long appointmentId
    ) {
        return ResponseEntity.ok(queueService.cancelAppointment(authentication.getName(), appointmentId));
    }
}