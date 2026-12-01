import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:smart_attendance/api/api_client.dart';
import 'package:smart_attendance/api/auth_api.dart';
import 'package:smart_attendance/api/session_storage.dart';
import 'package:smart_attendance/api/student_api.dart';
import 'package:smart_attendance/main.dart';
import 'package:smart_attendance/providers/auth_provider.dart';
import 'package:smart_attendance/providers/student_provider.dart';

void main() {
  testWidgets(
    'student and teacher roles route to their matching home screens',
    (tester) async {
      for (final role in ['ROLE_STUDENT', 'ROLE_TEACHER']) {
        final store = _MemorySessionStore(
          StoredSession(token: _token(role), expiresAt: DateTime.utc(2030)),
        );
        final provider = _provider(store);
        await provider.initialize();
        await tester.pumpWidget(
          MyApp(
            authProvider: provider,
            studentProvider: _studentProvider(store),
          ),
        );

        expect(
          find.text(role == 'ROLE_STUDENT' ? 'My courses' : 'Teacher home'),
          findsOneWidget,
        );

        await tester.pumpWidget(const SizedBox.shrink());
        provider.dispose();
      }
    },
  );

  testWidgets('login and registration password fields are obscured', (
    tester,
  ) async {
    final provider = _provider(_MemorySessionStore(null));
    addTearDown(provider.dispose);
    await provider.initialize();
    await tester.pumpWidget(
      MyApp(
        authProvider: provider,
        studentProvider: _studentProvider(_MemorySessionStore(null)),
      ),
    );

    expect(
      tester.widget<EditableText>(find.byType(EditableText).last).obscureText,
      isTrue,
    );

    await tester.tap(find.text('Create student account'));
    await tester.pumpAndSettle();

    expect(
      tester.widget<EditableText>(find.byType(EditableText).last).obscureText,
      isTrue,
    );
  });

  testWidgets('unsupported roles show an explanation and can log out', (
    tester,
  ) async {
    final store = _MemorySessionStore(
      StoredSession(token: _token('ROLE_ADMIN'), expiresAt: DateTime.utc(2030)),
    );
    final provider = _provider(store);
    addTearDown(provider.dispose);
    await provider.initialize();
    await tester.pumpWidget(
      MyApp(authProvider: provider, studentProvider: _studentProvider(store)),
    );

    expect(
      find.text('This app does not support the ADMIN role.'),
      findsOneWidget,
    );
    expect(find.text('Log out'), findsOneWidget);

    await tester.tap(find.text('Log out'));
    await tester.pumpAndSettle();

    expect(store.session, isNull);
    expect(find.text('Log in'), findsOneWidget);
  });

  testWidgets('malformed token is cleared and returns to login', (
    tester,
  ) async {
    final store = _MemorySessionStore(
      StoredSession(token: 'invalid', expiresAt: DateTime.utc(2030)),
    );
    final provider = _provider(store);
    addTearDown(provider.dispose);
    await provider.initialize();
    await tester.pumpWidget(
      MyApp(authProvider: provider, studentProvider: _studentProvider(store)),
    );

    expect(store.session, isNull);
    expect(find.text('Log in'), findsOneWidget);
  });

  testWidgets('failed session restore ends on the login screen', (
    tester,
  ) async {
    final store = _FailingSessionStore();
    final provider = _provider(store);
    addTearDown(provider.dispose);
    await tester.pumpWidget(
      MyApp(authProvider: provider, studentProvider: _studentProvider(store)),
    );

    final initialization = provider.initialize();
    await tester.pump();
    expect(find.byType(CircularProgressIndicator), findsOneWidget);

    store.failRead();
    await initialization;
    await tester.pumpAndSettle();

    expect(provider.status, AuthStatus.unauthenticated);
    expect(store.clearCount, 1);
    expect(find.text('Log in'), findsOneWidget);
  });
}

AuthProvider _provider(_MemorySessionStore store) {
  final client = ApiClient(
    baseUrl: 'http://localhost:8080',
    sessionStore: store,
    onUnauthorized: () {},
    client: MockClient((http.Request _) async => http.Response('{}', 200)),
  );
  return AuthProvider(
    authApi: AuthApi(client),
    sessionStore: store,
    now: () => DateTime.utc(2029),
  );
}

StudentProvider _studentProvider(_MemorySessionStore store) {
  final client = ApiClient(
    baseUrl: 'http://localhost:8080',
    sessionStore: store,
    onUnauthorized: () {},
    client: MockClient((http.Request _) async => http.Response('[]', 200)),
  );
  return StudentProvider(StudentApi(client));
}

String _token(String role) {
  final payload = base64Url.encode(
    utf8.encode(
      jsonEncode({
        'roles': [role],
      }),
    ),
  );
  return 'header.$payload.signature';
}

class _MemorySessionStore implements SessionStore {
  _MemorySessionStore(this.session);

  StoredSession? session;

  @override
  Future<StoredSession?> read() async => session;

  @override
  Future<void> write(StoredSession value) async {
    session = value;
  }

  @override
  Future<void> clear() async {
    session = null;
  }
}

class _FailingSessionStore extends _MemorySessionStore {
  _FailingSessionStore() : super(null);

  final _readCompleter = Completer<StoredSession?>();
  int clearCount = 0;

  @override
  Future<StoredSession?> read() {
    return _readCompleter.future;
  }

  void failRead() {
    _readCompleter.completeError(StateError('Storage read failed.'));
  }

  @override
  Future<void> clear() async {
    clearCount++;
    await super.clear();
  }
}
