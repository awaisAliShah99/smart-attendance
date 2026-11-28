package com.smartattendance.session.repository;

import com.smartattendance.session.domain.ClassSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClassSessionRepository extends JpaRepository<ClassSession, UUID> {
    List<ClassSession> findAllByCourse_IdOrderByStartsAtAsc(UUID courseId);
}
