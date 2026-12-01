import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:smart_attendance/api/api_client.dart';
import 'package:smart_attendance/api/session_storage.dart';
import 'package:smart_attendance/api/student_api.dart';
import 'package:smart_attendance/providers/student_provider.dart';

void main() {
  test('loads the courses array from the student endpoint', () async {
    final requests = <http.Request>[];
    final client = _apiClient((request) async {
      requests.add(request);
      return http.Response(
        jsonEncode([
          {
            'id': 'course-id',
            'code': 'BIO-1',
            'name': 'Biology',
            'teacherId': 'teacher-id',
          },
        ]),
        200,
      );
    });
    final api = StudentApi(client);

    final courses = await api.getCourses();

    expect(requests.single.url.path, '/api/courses');
    expect(courses.single.code, 'BIO-1');
    client.close();
  });

  test('sends exact enrollment and attendance request fields', () async {
    final requests = <http.Request>[];
    final client = _apiClient((request) async {
      requests.add(request);
      if (request.url.path == '/api/enrollments') {
        return http.Response(
          jsonEncode({
            'id': 'enrollment-id',
            'courseId': 'course-id',
            'studentId': 'student-id',
          }),
          201,
        );
      }
      return http.Response(
        jsonEncode({
          'id': 'attendance-id',
          'sessionId': 'session-id',
          'markedAt': '2026-12-01T10:00:00Z',
          'distanceMeters': 12.5,
        }),
        200,
      );
    });
    final api = StudentApi(client);

    await api.enrollWithCode('BIO-1');
    await api.markAttendance(
      sessionId: 'session-id',
      token: 'raw-signed-token',
      latitude: 1.25,
      longitude: -2.5,
    );

    expect(requests[0].url.path, '/api/enrollments');
    expect(jsonDecode(requests[0].body), {'courseCode': 'BIO-1'});
    expect(requests[1].url.path, '/api/sessions/session-id/attendance');
    expect(jsonDecode(requests[1].body), {
      'token': 'raw-signed-token',
      'latitude': 1.25,
      'longitude': -2.5,
    });
    client.close();
  });

  test('only HTTP 409 is classified as already marked', () async {
    final conflictProvider = _providerWithResponse(409);
    final conflict = await conflictProvider.markAttendance(
      sessionId: 'session-id',
      token: 'token',
      latitude: 0,
      longitude: 0,
    );
    expect(conflict, AttendanceSubmissionResult.alreadyMarked);
    conflictProvider.dispose();

    final badRequestProvider = _providerWithResponse(400);
    final badRequest = await badRequestProvider.markAttendance(
      sessionId: 'session-id',
      token: 'token',
      latitude: 0,
      longitude: 0,
    );
    expect(badRequest, AttendanceSubmissionResult.failed);
    badRequestProvider.dispose();
  });
}

StudentProvider _providerWithResponse(int statusCode) {
  return StudentProvider(
    StudentApi(
      _apiClient(
        (request) async =>
            http.Response(jsonEncode({'error': 'server detail'}), statusCode),
      ),
    ),
  );
}

ApiClient _apiClient(Future<http.Response> Function(http.Request) handler) {
  return ApiClient(
    baseUrl: 'http://localhost:8080',
    sessionStore: _MemorySessionStore(),
    onUnauthorized: () {},
    client: MockClient(handler),
  );
}

class _MemorySessionStore implements SessionStore {
  @override
  Future<void> clear() async {}

  @override
  Future<StoredSession?> read() async => null;

  @override
  Future<void> write(StoredSession session) async {}
}
