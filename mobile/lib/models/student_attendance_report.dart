class StudentAttendanceReport {
  const StudentAttendanceReport({required this.courses});

  final List<CourseAttendance> courses;

  factory StudentAttendanceReport.fromJson(Map<String, dynamic> json) {
    final courses = json['courses'];
    if (courses is! List) {
      throw const FormatException('Invalid attendance report response.');
    }
    return StudentAttendanceReport(
      courses: courses
          .map((course) {
            if (course is! Map<String, dynamic>) {
              throw const FormatException(
                'Invalid attendance report response.',
              );
            }
            return CourseAttendance.fromJson(course);
          })
          .toList(growable: false),
    );
  }
}

class CourseAttendance {
  const CourseAttendance({
    required this.courseId,
    required this.courseCode,
    required this.courseName,
    required this.attended,
    required this.totalEndedSessions,
    required this.percentage,
    required this.markedSessions,
  });

  final String courseId;
  final String courseCode;
  final String courseName;
  final int attended;
  final int totalEndedSessions;
  final double percentage;
  final List<MarkedSession> markedSessions;

  factory CourseAttendance.fromJson(Map<String, dynamic> json) {
    final courseId = json['courseId'];
    final courseCode = json['courseCode'];
    final courseName = json['courseName'];
    final attended = json['attended'];
    final totalEndedSessions = json['totalEndedSessions'];
    final percentage = json['percentage'];
    final markedSessions = json['markedSessions'];
    if (courseId is! String ||
        courseCode is! String ||
        courseName is! String ||
        attended is! int ||
        totalEndedSessions is! int ||
        percentage is! num ||
        markedSessions is! List) {
      throw const FormatException('Invalid course attendance response.');
    }
    return CourseAttendance(
      courseId: courseId,
      courseCode: courseCode,
      courseName: courseName,
      attended: attended,
      totalEndedSessions: totalEndedSessions,
      percentage: percentage.toDouble(),
      markedSessions: markedSessions
          .map((session) {
            if (session is! Map<String, dynamic>) {
              throw const FormatException('Invalid marked session response.');
            }
            return MarkedSession.fromJson(session);
          })
          .toList(growable: false),
    );
  }
}

class MarkedSession {
  const MarkedSession({
    required this.sessionId,
    required this.title,
    required this.markedAt,
  });

  final String sessionId;
  final String title;
  final DateTime markedAt;

  factory MarkedSession.fromJson(Map<String, dynamic> json) {
    final sessionId = json['sessionId'];
    final title = json['title'];
    final markedAt = json['markedAt'];
    if (sessionId is! String || title is! String || markedAt is! String) {
      throw const FormatException('Invalid marked session response.');
    }
    try {
      return MarkedSession(
        sessionId: sessionId,
        title: title,
        markedAt: DateTime.parse(markedAt),
      );
    } on FormatException {
      throw const FormatException('Invalid marked session response.');
    }
  }
}
