package com.malinda.mediqueue.controller;

import com.malinda.mediqueue.dto.*;
import com.malinda.mediqueue.service.DoctorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DoctorResponse> createDoctorProfile(@Valid @RequestBody DoctorProfileRequest request) {
        return new ResponseEntity<>(doctorService.createDoctorProfile(request), HttpStatus.CREATED);
    }

    @PostMapping("/schedules")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    public ResponseEntity<ScheduleResponse> createSchedule(@Valid @RequestBody ScheduleRequest request) {
        return new ResponseEntity<>(doctorService.createSchedule(request), HttpStatus.CREATED);
    }

    @GetMapping("/{doctorId}/schedules")
    public ResponseEntity<List<ScheduleResponse>> getAvailableSchedules(@PathVariable Long doctorId) {
        return ResponseEntity.ok(doctorService.getAvailableSchedules(doctorId));
    }

    @GetMapping
    public ResponseEntity<List<DoctorResponse>> getAllDoctors() {
        return ResponseEntity.ok(doctorService.getAllDoctors());
    }

    @GetMapping("/search")
    public ResponseEntity<List<DoctorResponse>> searchDoctors(@RequestParam String specialization) {
        return ResponseEntity.ok(doctorService.searchDoctorsBySpecialization(specialization));
    }
}