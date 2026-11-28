package com.smartattendance.course.service;

import com.smartattendance.common.error.ResourceNotFoundException;
import com.smartattendance.course.domain.Course;
import com.smartattendance.course.dto.CourseResponse;
import com.smartattendance.course.dto.CreateCourseRequest;
import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CourseService {
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public CourseService(CourseRepository courseRepository, EnrollmentRepository enrollmentRepository,
                         UserRepository userRepository) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CourseResponse createCourse(CreateCourseRequest request, String email) {
        User teacher = userRepository.findByEmailAndRole(email, UserRole.TEACHER)
                .orElseThrow(ResourceNotFoundException::new);
        Course course = new Course(request.code().trim(), request.name().trim(), teacher);
        return CourseResponse.from(courseRepository.save(course));
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> listCourses(String email) {
        User user = userRepository.findByEmail(email).orElseThrow(ResourceNotFoundException::new);
        if (user.getRole() == UserRole.TEACHER) {
            return courseRepository.findAllByTeacher_IdOrderByCodeAsc(user.getId())
                    .stream().map(CourseResponse::from).toList();
        }
        if (user.getRole() == UserRole.STUDENT) {
            return enrollmentRepository.findAllByStudent_Id(user.getId()).stream()
                    .map(enrollment -> CourseResponse.from(enrollment.getCourse())).toList();
        }
        throw new AccessDeniedException("Only teachers and students can list courses.");
    }

    @Transactional(readOnly = true)
    public Course requireOwnedCourse(UUID courseId, String email) {
        User teacher = userRepository.findByEmailAndRole(email, UserRole.TEACHER)
                .orElseThrow(ResourceNotFoundException::new);
        return courseRepository.findByIdAndTeacher_Id(courseId, teacher.getId())
                .orElseThrow(ResourceNotFoundException::new);
    }
}
