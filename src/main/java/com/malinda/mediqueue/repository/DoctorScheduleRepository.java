package com.malinda.mediqueue.repository;

import com.malinda.mediqueue.entity.DoctorSchedule;
import com.malinda.mediqueue.enums.ScheduleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, Long> {
    List<DoctorSchedule> findByDoctorIdAndScheduleDateGreaterThanEqualAndStatus(
            Long doctorId, LocalDate date, ScheduleStatus status
    );
}