package com.malinda.mediqueue.service;

import com.malinda.mediqueue.dto.AppointmentRequest;
import com.malinda.mediqueue.dto.AppointmentResponse;
import com.malinda.mediqueue.entity.Appointment;
import com.malinda.mediqueue.entity.DoctorSchedule;
import com.malinda.mediqueue.entity.User;
import com.malinda.mediqueue.enums.AppointmentStatus;
import com.malinda.mediqueue.enums.ScheduleStatus;
import com.malinda.mediqueue.exception.BusinessRuleException;
import com.malinda.mediqueue.exception.ResourceAlreadyExistsException;
import com.malinda.mediqueue.exception.ResourceNotFoundException;
import com.malinda.mediqueue.repository.AppointmentRepository;
import com.malinda.mediqueue.repository.DoctorScheduleRepository;
import com.malinda.mediqueue.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AppointmentQueueService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;

    private static final String LIVE_TOKEN_CACHE_PREFIX = "mediqueue:live_token:schedule:";

    /**
     * Books an appointment and assigns the next sequential token number.
     * Protected by JPA @Version optimistic locking to prevent race conditions.
     */
    @Transactional
    public AppointmentResponse bookAppointment(String patientEmail, AppointmentRequest request) {
        User patient = userRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated patient not found."));

        DoctorSchedule schedule = scheduleRepository.findById(request.scheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with ID: " + request.scheduleId()));

        if (schedule.getStatus() != ScheduleStatus.AVAILABLE) {
            throw new BusinessRuleException("This schedule is no longer available for booking.");
        }

        if (appointmentRepository.existsByPatientIdAndScheduleIdAndStatusNot(
                patient.getId(), schedule.getId(), AppointmentStatus.CANCELLED)) {
            throw new ResourceAlreadyExistsException("You already have an active appointment for this schedule.");
        }

        int maxCapacity = schedule.getDoctor().getMaxPatientsPerSession();
        int nextTokenNumber = schedule.getCurrentBookedCount() + 1;

        if (nextTokenNumber > maxCapacity) {
            schedule.setStatus(ScheduleStatus.FULL);
            scheduleRepository.save(schedule);
            throw new BusinessRuleException("Maximum patient capacity reached for this session.");
        }

        // Increment booked count and update status if full
        schedule.setCurrentBookedCount(nextTokenNumber);
        if (nextTokenNumber == maxCapacity) {
            schedule.setStatus(ScheduleStatus.FULL);
        }
        scheduleRepository.save(schedule);

        Appointment appointment = Appointment.builder()
                .patient(patient)
                .schedule(schedule)
                .tokenNumber(nextTokenNumber)
                .status(AppointmentStatus.BOOKED)
                .symptomsNote(request.symptomsNote())
                .build();

        Appointment savedAppointment = appointmentRepository.save(appointment);
        return mapToResponse(savedAppointment);
    }

    /**
     * Advances the live queue to the next patient token and updates the Redis cache.
     */
    @Transactional
    public Map<String, Object> callNextPatient(Long scheduleId) {
        DoctorSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with ID: " + scheduleId));

        int nextToken = schedule.getCurrentServingToken() + 1;
        if (nextToken > schedule.getCurrentBookedCount()) {
            throw new BusinessRuleException("No more booked patients waiting in the queue.");
        }

        // Mark the previous in-progress appointment as COMPLETED
        appointmentRepository.findByScheduleIdAndStatus(scheduleId, AppointmentStatus.IN_PROGRESS)
                .ifPresent(prev -> {
                    prev.setStatus(AppointmentStatus.COMPLETED);
                    appointmentRepository.save(prev);
                });

        // Update current appointment to IN_PROGRESS
        List<Appointment> appointments = appointmentRepository.findByScheduleIdOrderByTokenNumberAsc(scheduleId);
        appointments.stream()
                .filter(a -> a.getTokenNumber().equals(nextToken))
                .findFirst()
                .ifPresent(curr -> {
                    curr.setStatus(AppointmentStatus.IN_PROGRESS);
                    appointmentRepository.save(curr);
                });

        schedule.setCurrentServingToken(nextToken);
        scheduleRepository.save(schedule);

        // Cache the live serving token in Redis with a 12-hour TTL for ultra-fast reads
        String cacheKey = LIVE_TOKEN_CACHE_PREFIX + scheduleId;
        redisTemplate.opsForValue().set(cacheKey, String.valueOf(nextToken), Duration.ofHours(12));

        return Map.of(
                "scheduleId", scheduleId,
                "currentServingToken", nextToken,
                "totalBooked", schedule.getCurrentBookedCount(),
                "source", "DATABASE_AND_CACHE_UPDATED"
        );
    }

    /**
     * Retrieves the currently serving token using a Cache-Aside strategy (Redis first, MySQL fallback).
     */
    public Map<String, Object> getLiveQueueStatus(Long scheduleId) {
        String cacheKey = LIVE_TOKEN_CACHE_PREFIX + scheduleId;
        String cachedToken = redisTemplate.opsForValue().get(cacheKey);

        if (cachedToken != null) {
            return Map.of(
                    "scheduleId", scheduleId,
                    "currentServingToken", Integer.parseInt(cachedToken),
                    "source", "REDIS_CACHE_HIT"
            );
        }

        DoctorSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with ID: " + scheduleId));

        // Populate Redis cache on cache miss
        redisTemplate.opsForValue().set(
                cacheKey,
                String.valueOf(schedule.getCurrentServingToken()),
                Duration.ofHours(12)
        );

        return Map.of(
                "scheduleId", scheduleId,
                "currentServingToken", schedule.getCurrentServingToken(),
                "source", "MYSQL_DB_CACHE_MISS"
        );
    }

    private AppointmentResponse mapToResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getPatient().getFullName(),
                appointment.getSchedule().getDoctor().getUser().getFullName(),
                appointment.getSchedule().getDoctor().getSpecialization(),
                appointment.getSchedule().getScheduleDate(),
                appointment.getTokenNumber(),
                appointment.getSchedule().getCurrentServingToken(),
                appointment.getStatus(),
                appointment.getBookedAt()
        );
    }

    /**
     * Retrieves all appointments booked by the currently authenticated patient.
     */
    public List<AppointmentResponse> getMyAppointments(String patientEmail) {
        User patient = userRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated patient not found."));

        return appointmentRepository.findByPatientIdOrderByBookedAtDesc(patient.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Allows a patient to cancel their own booked appointment.
     */
    @Transactional
    public AppointmentResponse cancelAppointment(String patientEmail, Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with ID: " + appointmentId));

        if (!appointment.getPatient().getEmail().equals(patientEmail)) {
            throw new BusinessRuleException("You can only cancel your own appointments.");
        }

        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new BusinessRuleException("Only appointments with BOOKED status can be cancelled.");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        Appointment updatedAppointment = appointmentRepository.save(appointment);
        return mapToResponse(updatedAppointment);
    }
}