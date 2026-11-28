package com.smartattendance.attendance.repository;

import com.smartattendance.attendance.domain.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {
    boolean existsBySession_IdAndStudent_Id(UUID sessionId, UUID studentId);

    List<Attendance> findAllBySession_IdOrderByMarkedAtAsc(UUID sessionId);

    List<Attendance> findAllBySession_IdIn(Collection<UUID> sessionIds);

    @Modifying
    @Query(value = """
            INSERT INTO attendance (id, session_id, student_id, marked_at, distance_meters)
            VALUES (:id, :sessionId, :studentId, :markedAt, :distanceMeters)
            ON CONFLICT (session_id, student_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("sessionId") UUID sessionId,
                       @Param("studentId") UUID studentId, @Param("markedAt") Instant markedAt,
                       @Param("distanceMeters") double distanceMeters);
}
