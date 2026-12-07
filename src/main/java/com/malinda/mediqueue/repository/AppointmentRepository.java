package com.malinda.mediqueue.repository;

import com.malinda.mediqueue.entity.Appointment;
import com.malinda.mediqueue.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPatientIdOrderByBookedAtDesc(Long patientId);
    List<Appointment> findByScheduleIdOrderByTokenNumberAsc(Long scheduleId);
    Optional<Appointment> findByScheduleIdAndStatus(Long scheduleId, AppointmentStatus status);
    boolean existsByPatientIdAndScheduleIdAndStatusNot(Long patientId, Long scheduleId, AppointmentStatus status);
}