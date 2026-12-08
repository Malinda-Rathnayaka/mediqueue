package com.malinda.mediqueue.service;

import com.malinda.mediqueue.dto.AppointmentRequest;
import com.malinda.mediqueue.dto.AppointmentResponse;
import com.malinda.mediqueue.entity.Appointment;
import com.malinda.mediqueue.entity.Doctor;
import com.malinda.mediqueue.entity.DoctorSchedule;
import com.malinda.mediqueue.entity.User;
import com.malinda.mediqueue.enums.AppointmentStatus;
import com.malinda.mediqueue.enums.Role;
import com.malinda.mediqueue.enums.ScheduleStatus;
import com.malinda.mediqueue.exception.BusinessRuleException;
import com.malinda.mediqueue.repository.AppointmentRepository;
import com.malinda.mediqueue.repository.DoctorScheduleRepository;
import com.malinda.mediqueue.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentQueueServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private DoctorScheduleRepository scheduleRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private AppointmentQueueService queueService;

    private User patient;
    private DoctorSchedule schedule;

    @BeforeEach
    void setUp() {
        patient = User.builder()
                .id(1L)
                .fullName("Nimal Silva")
                .email("nimal@gmail.com")
                .role(Role.PATIENT)
                .build();

        User doctorUser = User.builder()
                .id(2L)
                .fullName("Dr. Kasun Perera")
                .role(Role.DOCTOR)
                .build();

        Doctor doctor = Doctor.builder()
                .id(1L)
                .user(doctorUser)
                .specialization("Cardiologist")
                .consultationFee(new BigDecimal("3500.00"))
                .maxPatientsPerSession(2)
                .build();

        schedule = DoctorSchedule.builder()
                .id(1L)
                .doctor(doctor)
                .scheduleDate(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(16, 0))
                .endTime(LocalTime.of(19, 0))
                .currentBookedCount(0)
                .currentServingToken(0)
                .status(ScheduleStatus.AVAILABLE)
                .build();
    }

    @Test
    void bookAppointment_ShouldAssignSequentialToken_WhenSlotIsAvailable() {
        AppointmentRequest request = new AppointmentRequest(1L, "Fever and headache");

        when(userRepository.findByEmail("nimal@gmail.com")).thenReturn(Optional.of(patient));
        when(scheduleRepository.findById(1L)).thenReturn(Optional.of(schedule));
        when(appointmentRepository.existsByPatientIdAndScheduleIdAndStatusNot(1L, 1L, AppointmentStatus.CANCELLED))
                .thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment saved = invocation.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        AppointmentResponse response = queueService.bookAppointment("nimal@gmail.com", request);

        assertNotNull(response);
        assertEquals(1, response.tokenNumber());
        assertEquals(AppointmentStatus.BOOKED, response.status());
        assertEquals(1, schedule.getCurrentBookedCount());
        verify(scheduleRepository, times(1)).save(schedule);
    }

    @Test
    void bookAppointment_ShouldThrowBusinessRuleException_WhenScheduleIsFull() {
        schedule.setStatus(ScheduleStatus.FULL);
        AppointmentRequest request = new AppointmentRequest(1L, "Checkup");

        when(userRepository.findByEmail("nimal@gmail.com")).thenReturn(Optional.of(patient));
        when(scheduleRepository.findById(1L)).thenReturn(Optional.of(schedule));

        assertThrows(BusinessRuleException.class, () ->
                queueService.bookAppointment("nimal@gmail.com", request)
        );
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void getLiveQueueStatus_ShouldReturnFromRedis_OnCacheHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("mediqueue:live_token:schedule:1")).thenReturn("5");

        var result = queueService.getLiveQueueStatus(1L);

        assertEquals(5, result.get("currentServingToken"));
        assertEquals("REDIS_CACHE_HIT", result.get("source"));
        verify(scheduleRepository, never()).findById(any());
    }
}