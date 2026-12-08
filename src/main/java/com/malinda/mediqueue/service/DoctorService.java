package com.malinda.mediqueue.service;

import com.malinda.mediqueue.dto.*;
import com.malinda.mediqueue.entity.Doctor;
import com.malinda.mediqueue.entity.DoctorSchedule;
import com.malinda.mediqueue.entity.User;
import com.malinda.mediqueue.enums.Role;
import com.malinda.mediqueue.enums.ScheduleStatus;
import com.malinda.mediqueue.exception.BusinessRuleException;
import com.malinda.mediqueue.exception.ResourceAlreadyExistsException;
import com.malinda.mediqueue.exception.ResourceNotFoundException;
import com.malinda.mediqueue.repository.DoctorRepository;
import com.malinda.mediqueue.repository.DoctorScheduleRepository;
import com.malinda.mediqueue.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final DoctorScheduleRepository scheduleRepository;

    @Transactional
    public DoctorResponse createDoctorProfile(DoctorProfileRequest request) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + request.userId()));

        if (user.getRole() != Role.DOCTOR) {
            throw new BusinessRuleException("Assigned user must have the DOCTOR role.");
        }

        if (doctorRepository.existsBySlmcRegNo(request.slmcRegNo())) {
            throw new ResourceAlreadyExistsException("SLMC Registration Number already exists: " + request.slmcRegNo());
        }

        Doctor doctor = Doctor.builder()
                .user(user)
                .specialization(request.specialization())
                .slmcRegNo(request.slmcRegNo())
                .consultationFee(request.consultationFee())
                .maxPatientsPerSession(request.maxPatientsPerSession())
                .build();

        Doctor savedDoctor = doctorRepository.save(doctor);
        return mapToDoctorResponse(savedDoctor);
    }

    @Transactional
    public ScheduleResponse createSchedule(ScheduleRequest request) {
        Doctor doctor = doctorRepository.findById(request.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with ID: " + request.doctorId()));

        if (!request.endTime().isAfter(request.startTime())) {
            throw new BusinessRuleException("End time must be after start time.");
        }

        DoctorSchedule schedule = DoctorSchedule.builder()
                .doctor(doctor)
                .scheduleDate(request.scheduleDate())
                .startTime(request.startTime())
                .endTime(request.endTime())
                .currentBookedCount(0)
                .currentServingToken(0)
                .status(ScheduleStatus.AVAILABLE)
                .build();

        DoctorSchedule savedSchedule = scheduleRepository.save(schedule);
        return mapToScheduleResponse(savedSchedule);
    }

    public List<ScheduleResponse> getAvailableSchedules(Long doctorId) {
        return scheduleRepository
                .findByDoctorIdAndScheduleDateGreaterThanEqualAndStatus(doctorId, LocalDate.now(), ScheduleStatus.AVAILABLE)
                .stream()
                .map(this::mapToScheduleResponse)
                .toList();
    }

    private DoctorResponse mapToDoctorResponse(Doctor doctor) {
        return new DoctorResponse(
                doctor.getId(),
                doctor.getUser().getFullName(),
                doctor.getUser().getEmail(),
                doctor.getSpecialization(),
                doctor.getSlmcRegNo(),
                doctor.getConsultationFee(),
                doctor.getMaxPatientsPerSession()
        );
    }

    private ScheduleResponse mapToScheduleResponse(DoctorSchedule schedule) {
        return new ScheduleResponse(
                schedule.getId(),
                schedule.getDoctor().getId(),
                schedule.getDoctor().getUser().getFullName(),
                schedule.getDoctor().getSpecialization(),
                schedule.getScheduleDate(),
                schedule.getStartTime(),
                schedule.getEndTime(),
                schedule.getCurrentBookedCount(),
                schedule.getDoctor().getMaxPatientsPerSession(),
                schedule.getCurrentServingToken(),
                schedule.getStatus()
        );
    }

    public List<DoctorResponse> getAllDoctors() {
        return doctorRepository.findAll()
                .stream()
                .map(this::mapToDoctorResponse)
                .toList();
    }

    public List<DoctorResponse> searchDoctorsBySpecialization(String specialization) {
        return doctorRepository.findBySpecializationIgnoreCase(specialization)
                .stream()
                .map(this::mapToDoctorResponse)
                .toList();
    }
}