package com.smartattendance.enrollment.repository;

import com.smartattendance.enrollment.domain.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    boolean existsByCourse_IdAndStudent_Id(UUID courseId, UUID studentId);

    List<Enrollment> findAllByCourse_Id(UUID courseId);

    List<Enrollment> findAllByCourse_IdOrderByStudent_NameAsc(UUID courseId);

    List<Enrollment> findAllByStudent_Id(UUID studentId);
}
