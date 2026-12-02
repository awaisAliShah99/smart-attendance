import 'package:flutter/foundation.dart';

import '../api/api_client.dart';
import '../api/student_api.dart';
import '../models/class_session.dart';
import '../models/course.dart';
import '../models/student_attendance_report.dart';

enum AttendanceSubmissionResult { success, alreadyMarked, failed }

class StudentProvider extends ChangeNotifier {
  StudentProvider(this._studentApi);

  final StudentApi _studentApi;

  List<Course> courses = const [];
  final Map<String, List<ClassSession>> sessionsByCourse = {};
  final Set<String> loadingSessionCourseIds = {};
  final Map<String, String> sessionErrorsByCourse = {};
  StudentAttendanceReport? attendanceReport;
  bool isLoadingCourses = false;
  bool isLoadingHistory = false;
  bool isEnrolling = false;
  String? coursesError;
  String? historyError;

  Future<void> loadCourses() async {
    isLoadingCourses = true;
    coursesError = null;
    notifyListeners();
    try {
      courses = await _studentApi.getCourses();
    } on ApiException catch (exception) {
      coursesError = exception.message;
    } on FormatException {
      coursesError = 'The server returned an invalid response.';
    } finally {
      isLoadingCourses = false;
      notifyListeners();
    }
  }

  Future<String?> enrollWithCode(String courseCode) async {
    isEnrolling = true;
    notifyListeners();
    try {
      await _studentApi.enrollWithCode(courseCode);
      await loadCourses();
      return null;
    } on ApiException catch (exception) {
      if (exception.statusCode == 409) {
        return 'You are already enrolled in this course.';
      }
      return exception.message;
    } on FormatException {
      return 'The server returned an invalid response.';
    } finally {
      isEnrolling = false;
      notifyListeners();
    }
  }

  Future<void> loadSessions(String courseId) async {
    loadingSessionCourseIds.add(courseId);
    sessionErrorsByCourse.remove(courseId);
    notifyListeners();
    try {
      sessionsByCourse[courseId] = await _studentApi.getSessions(courseId);
    } on ApiException catch (exception) {
      sessionErrorsByCourse[courseId] = exception.message;
    } on FormatException {
      sessionErrorsByCourse[courseId] =
          'The server returned an invalid response.';
    } finally {
      loadingSessionCourseIds.remove(courseId);
      notifyListeners();
    }
  }

  Future<void> loadAttendanceHistory() async {
    isLoadingHistory = true;
    historyError = null;
    notifyListeners();
    try {
      attendanceReport = await _studentApi.getAttendanceHistory();
    } on ApiException catch (exception) {
      historyError = exception.message;
    } on FormatException {
      historyError = 'The server returned an invalid response.';
    } finally {
      isLoadingHistory = false;
      notifyListeners();
    }
  }

  Future<AttendanceSubmissionResult> markAttendance({
    required String sessionId,
    required String token,
    required double latitude,
    required double longitude,
  }) async {
    try {
      await _studentApi.markAttendance(
        sessionId: sessionId,
        token: token,
        latitude: latitude,
        longitude: longitude,
      );
      return AttendanceSubmissionResult.success;
    } on ApiException catch (exception) {
      return exception.statusCode == 409
          ? AttendanceSubmissionResult.alreadyMarked
          : AttendanceSubmissionResult.failed;
    } on FormatException {
      return AttendanceSubmissionResult.failed;
    }
  }
}
