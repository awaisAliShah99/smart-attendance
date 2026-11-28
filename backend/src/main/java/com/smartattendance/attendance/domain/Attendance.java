package com.smartattendance.attendance.domain;

import com.smartattendance.session.domain.ClassSession;
import com.smartattendance.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "attendance")
public class Attendance {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private ClassSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "marked_at", nullable = false)
    private Instant markedAt;

    @Column(name = "distance_meters", nullable = false)
    private double distanceMeters;

    protected Attendance() {
    }

    public Attendance(UUID id, ClassSession session, User student, Instant markedAt, double distanceMeters) {
        this.id = id;
        this.session = session;
        this.student = student;
        this.markedAt = markedAt;
        this.distanceMeters = distanceMeters;
    }

    public UUID getId() {
        return id;
    }

    public ClassSession getSession() {
        return session;
    }

    public User getStudent() {
        return student;
    }

    public Instant getMarkedAt() {
        return markedAt;
    }

    public double getDistanceMeters() {
        return distanceMeters;
    }
}
