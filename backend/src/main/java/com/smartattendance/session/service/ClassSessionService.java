package com.smartattendance.session.service;

import com.smartattendance.common.error.ResourceNotFoundException;
import com.smartattendance.course.domain.Course;
import com.smartattendance.course.repository.CourseRepository;
import com.smartattendance.course.service.CourseService;
import com.smartattendance.enrollment.repository.EnrollmentRepository;
import com.smartattendance.session.domain.ClassSession;
import com.smartattendance.session.dto.ClassSessionResponse;
import com.smartattendance.session.dto.CreateSessionRequest;
import com.smartattendance.session.repository.ClassSessionRepository;
import com.smartattendance.user.domain.User;
import com.smartattendance.user.domain.UserRole;
import com.smartattendance.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ClassSessionService {
    private final ClassSessionRepository classSessionRepository;
    private final CourseRepository courseRepository;
    private final CourseService courseService;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public ClassSessionService(ClassSessionRepository classSessionRepository, CourseRepository courseRepository,
                               CourseService courseService, EnrollmentRepository enrollmentRepository,
                               UserRepository userRepository) {
        this.classSessionRepository = classSessionRepository;
        this.courseRepository = courseRepository;
        this.courseService = courseService;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ClassSessionResponse createSession(UUID courseId, CreateSessionRequest request, String email) {
        Course course = courseService.requireOwnedCourse(courseId, email);
        ClassSession session = new ClassSession(course, request.title().trim(), request.startsAt(), request.endsAt(),
                request.latitude(), request.longitude(), request.radiusMeters());
        return ClassSessionResponse.from(classSessionRepository.save(session));
    }

    @Transactional(readOnly = true)
    public List<ClassSessionResponse> listSessions(UUID courseId, String email) {
        Course course = courseRepository.findById(courseId).orElseThrow(ResourceNotFoundException::new);
        User user = userRepository.findByEmail(email).orElseThrow(ResourceNotFoundException::new);
        boolean canAccess = user.getRole() == UserRole.TEACHER
                ? course.getTeacher().getId().equals(user.getId())
                : user.getRole() == UserRole.STUDENT
                && enrollmentRepository.existsByCourse_IdAndStudent_Id(courseId, user.getId());
        if (!canAccess) {
            throw new ResourceNotFoundException();
        }
        return classSessionRepository.findAllByCourse_IdOrderByStartsAtAsc(courseId).stream()
                .map(ClassSessionResponse::from).toList();
    }
}
