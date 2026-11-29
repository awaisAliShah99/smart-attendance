import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:smart_attendance/api/api_client.dart';
import 'package:smart_attendance/api/auth_api.dart';
import 'package:smart_attendance/api/session_storage.dart';
import 'package:smart_attendance/providers/auth_provider.dart';

void main() {
  test(
    'login normalizes email and stores only token and absolute expiry',
    () async {
      final store = _MemorySessionStore(null);
      final requestBodies = <Map<String, dynamic>>[];
      final provider = _provider(
        store,
        now: () => DateTime.utc(2029),
        client: MockClient((request) async {
          requestBodies.add(jsonDecode(request.body) as Map<String, dynamic>);
          return http.Response(
            jsonEncode({
              'accessToken': _token('ROLE_STUDENT'),
              'tokenType': 'Bearer',
              'expiresIn': 3600,
              'user': {
                'id': 'user-id',
                'name': 'Student Name',
                'email': 'student@example.com',
                'role': 'STUDENT',
              },
            }),
            200,
          );
        }),
      );
      addTearDown(provider.dispose);

      final now = DateTime.utc(2029);
      await provider.login(
        email: '  STUDENT@Example.COM ',
        password: 'password',
      );

      expect(requestBodies, hasLength(1));
      expect(requestBodies.single['email'], 'student@example.com');
      expect(requestBodies.single['password'], 'password');
      expect(store.session?.token, _token('ROLE_STUDENT'));
      expect(store.session?.expiresAt, now.add(const Duration(seconds: 3600)));
    },
  );

  test('expired session is discarded during initialization', () async {
    final store = _MemorySessionStore(
      StoredSession(
        token: _token('ROLE_STUDENT'),
        expiresAt: DateTime.utc(2025),
      ),
    );
    final provider = _provider(store);
    addTearDown(provider.dispose);

    await provider.initialize();

    expect(provider.isAuthenticated, isFalse);
    expect(store.session, isNull);
  });

  test(
    'valid session restores role from JWT payload without user data',
    () async {
      final store = _MemorySessionStore(
        StoredSession(
          token: _token('ROLE_TEACHER'),
          expiresAt: DateTime.utc(2030),
        ),
      );
      final provider = _provider(store);
      addTearDown(provider.dispose);

      await provider.initialize();

      expect(provider.isAuthenticated, isTrue);
      expect(provider.role, 'TEACHER');
      expect(store.session?.token, _token('ROLE_TEACHER'));
    },
  );

  test('role-less token is discarded during initialization', () async {
    final store = _MemorySessionStore(
      StoredSession(token: _token(null), expiresAt: DateTime.utc(2030)),
    );
    final provider = _provider(store);
    addTearDown(provider.dispose);

    await provider.initialize();

    expect(provider.isAuthenticated, isFalse);
    expect(store.session, isNull);
  });
}

AuthProvider _provider(
  _MemorySessionStore store, {
  http.Client? client,
  DateTime Function()? now,
}) {
  final apiClient = ApiClient(
    baseUrl: 'http://localhost:8080',
    sessionStore: store,
    onUnauthorized: () {},
    client:
        client ??
        MockClient((http.Request _) async => http.Response('{}', 200)),
  );
  return AuthProvider(
    authApi: AuthApi(apiClient),
    sessionStore: store,
    now: now ?? () => DateTime.utc(2029),
  );
}

String _token(String? role) {
  final payload = base64Url.encode(
    utf8.encode(
      jsonEncode(
        role == null
            ? {}
            : {
                'roles': [role],
              },
      ),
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
