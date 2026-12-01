package com.smartattendance.enrollment.service;

import com.smartattendance.common.error.ResourceNotFoundException;
import com.smartattendance.course.domain.Course;
import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.enrollment.domain.Enrollment;
import com.smartattendance.enrollment.dto.EnrollmentResponse;
import com.smartattendance.enrollment.dto.StudentResponse;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class EnrollmentService {
    private static final String UNIQUE_ENROLLMENT_CONSTRAINT = "uq_enrollments_course_student";

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public EnrollmentService(CourseRepository courseRepository, EnrollmentRepository enrollmentRepository,
                             UserRepository userRepository) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public EnrollmentResponse enroll(UUID courseId, String email) {
        Course course = courseRepository.findById(courseId).orElseThrow(ResourceNotFoundException::new);
        return enroll(course, email);
    }

    @Transactional
    public EnrollmentResponse enroll(String courseCode, String email) {
        Course course = courseRepository.findByCodeIgnoreCase(courseCode.trim())
                .orElseThrow(ResourceNotFoundException::new);
        return enroll(course, email);
    }

    private EnrollmentResponse enroll(Course course, String email) {
        User student = userRepository.findByEmailAndRole(email, UserRole.STUDENT)
                .orElseThrow(ResourceNotFoundException::new);
        if (enrollmentRepository.existsByCourse_IdAndStudent_Id(course.getId(), student.getId())) {
            throw new DuplicateEnrollmentException();
        }

        try {
            Enrollment enrollment = enrollmentRepository.saveAndFlush(new Enrollment(course, student));
            return EnrollmentResponse.from(enrollment);
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueEnrollmentViolation(exception)) {
                throw new DuplicateEnrollmentException();
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> listStudents(UUID courseId, String email) {
        Course course = courseRepository.findById(courseId).orElseThrow(ResourceNotFoundException::new);
        User teacher = userRepository.findByEmailAndRole(email, UserRole.TEACHER)
                .orElseThrow(ResourceNotFoundException::new);
        if (!course.getTeacher().getId().equals(teacher.getId())) {
            throw new ResourceNotFoundException();
        }
        return enrollmentRepository.findAllByCourse_Id(courseId).stream()
                .map(enrollment -> StudentResponse.from(enrollment.getStudent())).toList();
    }

    private boolean isUniqueEnrollmentViolation(DataIntegrityViolationException exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && UNIQUE_ENROLLMENT_CONSTRAINT.equals(violation.getConstraintName())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
