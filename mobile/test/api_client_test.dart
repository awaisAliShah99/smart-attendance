import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:smart_attendance/api/api_client.dart';
import 'package:smart_attendance/api/session_storage.dart';

void main() {
  test('401 clears the stored session and invokes the auth callback', () async {
    final store = _MemorySessionStore(
      StoredSession(
        token: 'test-token',
        expiresAt: DateTime.now().toUtc().add(const Duration(hours: 1)),
      ),
    );
    var unauthorizedCallbackCalled = false;
    final client = ApiClient(
      baseUrl: 'http://localhost:8080',
      sessionStore: store,
      onUnauthorized: () => unauthorizedCallbackCalled = true,
      client: MockClient(
        (http.Request _) async =>
            http.Response(jsonEncode({'error': 'Unauthorized'}), 401),
      ),
    );

    await expectLater(
      client.postJson('api/auth/login', body: const {}),
      throwsA(isA<ApiException>()),
    );

    expect(store.session, isNull);
    expect(unauthorizedCallbackCalled, isTrue);
    client.close();
  });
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
