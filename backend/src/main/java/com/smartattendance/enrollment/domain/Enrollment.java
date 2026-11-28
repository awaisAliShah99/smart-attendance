package com.smartattendance.enrollment.domain;

import com.smartattendance.course.domain.Course;
import com.smartattendance.user.domain.User;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "enrollments")
public class Enrollment {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    protected Enrollment() {
    }

    public Enrollment(Course course, User student) {
        this.id = UUID.randomUUID();
        this.course = course;
        this.student = student;
    }

    public UUID getId() {
        return id;
    }

    public Course getCourse() {
        return course;
    }

    public User getStudent() {
        return student;
    }
}
