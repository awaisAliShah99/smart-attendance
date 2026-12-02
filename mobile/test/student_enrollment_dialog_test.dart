import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:provider/provider.dart';
import 'package:smart_attendance/api/api_client.dart';
import 'package:smart_attendance/api/auth_api.dart';
import 'package:smart_attendance/api/session_storage.dart';
import 'package:smart_attendance/api/student_api.dart';
import 'package:smart_attendance/providers/auth_provider.dart';
import 'package:smart_attendance/providers/student_provider.dart';
import 'package:smart_attendance/screens/student_home_screen.dart';

void main() {
  for (final scenario in [
    (statusCode: 201, expectedMessage: 'Enrolled in course.'),
    (
      statusCode: 409,
      expectedMessage: 'You are already enrolled in this course.',
    ),
  ]) {
    testWidgets(
      'enrollment dialog closes cleanly for HTTP ${scenario.statusCode}',
      (tester) async {
        var enrollmentRequests = 0;
        final store = _MemorySessionStore();
        final studentProvider = StudentProvider(
          StudentApi(
            _client(store, (request) async {
              if (request.method == 'GET' &&
                  request.url.path == '/api/courses') {
                return http.Response('[]', 200);
              }
              if (request.method == 'POST' &&
                  request.url.path == '/api/enrollments') {
                enrollmentRequests++;
                if (scenario.statusCode == 409) {
                  return http.Response(
                    jsonEncode({'error': 'Already enrolled'}),
                    scenario.statusCode,
                  );
                }
                return http.Response(
                  jsonEncode({
                    'id': 'enrollment-id',
                    'courseId': 'course-id',
                    'studentId': 'student-id',
                  }),
                  scenario.statusCode,
                );
              }
              return http.Response('Not found', 404);
            }),
          ),
        );
        final authProvider = AuthProvider(
          authApi: AuthApi(
            _client(store, (_) async => http.Response('{}', 200)),
          ),
          sessionStore: store,
        );
        addTearDown(studentProvider.dispose);
        addTearDown(authProvider.dispose);

        await tester.pumpWidget(
          MultiProvider(
            providers: [
              ChangeNotifierProvider<StudentProvider>.value(
                value: studentProvider,
              ),
              ChangeNotifierProvider<AuthProvider>.value(value: authProvider),
            ],
            child: const MaterialApp(home: StudentHomeScreen()),
          ),
        );
        await tester.pumpAndSettle();

        await tester.tap(find.text('Enroll with course code'));
        await tester.pumpAndSettle();
        await tester.enterText(find.byType(TextField), 'BIO-1');
        await tester.tap(find.widgetWithText(FilledButton, 'Enroll'));
        await tester.pumpAndSettle();

        expect(enrollmentRequests, 1);
        expect(find.text(scenario.expectedMessage), findsOneWidget);
        expect(tester.takeException(), isNull);
      },
    );
  }
}

ApiClient _client(
  SessionStore store,
  Future<http.Response> Function(http.Request) handler,
) {
  return ApiClient(
    baseUrl: 'http://localhost:8080',
    sessionStore: store,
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
