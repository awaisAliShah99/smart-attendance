package com.smartattendance.course.repository;

import com.smartattendance.course.domain.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, UUID> {
    List<Course> findAllByTeacher_IdOrderByCodeAsc(UUID teacherId);

    Optional<Course> findByIdAndTeacher_Id(UUID id, UUID teacherId);

    Optional<Course> findByCodeIgnoreCase(String code);
}
