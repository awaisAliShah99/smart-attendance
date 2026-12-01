import 'api_client.dart';
import '../models/attendance_response.dart';
import '../models/class_session.dart';
import '../models/course.dart';
import '../models/enrollment.dart';
import '../models/student_attendance_report.dart';

class StudentApi {
  const StudentApi(this._client);

  final ApiClient _client;

  Future<List<Course>> getCourses() async {
    final response = await _client.getJson('api/courses');
    return _parseList(response, Course.fromJson);
  }

  Future<Enrollment> enrollWithCode(String courseCode) async {
    final response = await _client.postJson(
      'api/enrollments',
      body: {'courseCode': courseCode},
    );
    return Enrollment.fromJson(response);
  }

  Future<List<ClassSession>> getSessions(String courseId) async {
    final response = await _client.getJson('api/courses/$courseId/sessions');
    return _parseList(response, ClassSession.fromJson);
  }

  Future<AttendanceResponse> markAttendance({
    required String sessionId,
    required String token,
    required double latitude,
    required double longitude,
  }) async {
    final response = await _client.postJson(
      'api/sessions/$sessionId/attendance',
      body: {'token': token, 'latitude': latitude, 'longitude': longitude},
    );
    return AttendanceResponse.fromJson(response);
  }

  Future<StudentAttendanceReport> getAttendanceHistory() async {
    final response = await _client.getJson('api/me/attendance');
    if (response is! Map<String, dynamic>) {
      throw const FormatException('Invalid attendance report response.');
    }
    return StudentAttendanceReport.fromJson(response);
  }

  List<T> _parseList<T>(
    Object? response,
    T Function(Map<String, dynamic>) parse,
  ) {
    if (response is! List) {
      throw const FormatException('The server returned an invalid response.');
    }
    return response
        .map((item) {
          if (item is! Map<String, dynamic>) {
            throw const FormatException(
              'The server returned an invalid response.',
            );
          }
          return parse(item);
        })
        .toList(growable: false);
  }
}
