import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter/services.dart';

class StoredSession {
  const StoredSession({required this.token, required this.expiresAt});

  final String token;
  final DateTime expiresAt;
}

abstract interface class SessionStore {
  Future<StoredSession?> read();
  Future<void> write(StoredSession session);
  Future<void> clear();
}

class SecureSessionStore implements SessionStore {
  SecureSessionStore({FlutterSecureStorage? storage})
    : _storage = storage ?? const FlutterSecureStorage();

  static const _tokenKey = 'auth_token';
  static const _expiryKey = 'auth_expires_at';

  final FlutterSecureStorage _storage;

  @override
  Future<StoredSession?> read() async {
    final token = await _storage.read(key: _tokenKey);
    final expiresAt = await _storage.read(key: _expiryKey);
    if (token == null || expiresAt == null) {
      if (token != null || expiresAt != null) {
        await clear();
      }
      return null;
    }

    return StoredSession(
      token: token,
      expiresAt: DateTime.parse(expiresAt).toUtc(),
    );
  }

  @override
  Future<void> write(StoredSession session) async {
    try {
      await _storage.write(key: _tokenKey, value: session.token);
      await _storage.write(
        key: _expiryKey,
        value: session.expiresAt.toUtc().toIso8601String(),
      );
    } on PlatformException {
      await clear();
      rethrow;
    }
  }

  @override
  Future<void> clear() async {
    await _storage.delete(key: _tokenKey);
    await _storage.delete(key: _expiryKey);
  }
}
