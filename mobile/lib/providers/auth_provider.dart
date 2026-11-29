import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import '../api/api_client.dart';
import '../api/auth_api.dart';
import '../api/session_storage.dart';
import '../models/auth_response.dart';

enum AuthStatus { initializing, unauthenticated, authenticated, error }

class AuthProvider extends ChangeNotifier {
  AuthProvider({
    required this.authApi,
    required this.sessionStore,
    DateTime Function()? now,
  }) : _now = now ?? DateTime.now;

  final AuthApi authApi;
  final SessionStore sessionStore;
  final DateTime Function() _now;

  AuthStatus _status = AuthStatus.initializing;
  String? _role;
  String? _errorMessage;
  bool _isLoading = false;

  AuthStatus get status => _status;
  String? get role => _role;
  String? get errorMessage => _errorMessage;
  bool get isLoading => _isLoading;
  bool get isAuthenticated => _status == AuthStatus.authenticated;

  Future<void> initialize() async {
    _status = AuthStatus.initializing;
    _errorMessage = null;
    notifyListeners();

    try {
      final session = await sessionStore
          .read()
          .timeout(const Duration(seconds: 5));
      if (session == null) {
        _setUnauthenticated();
      } else if (!session.expiresAt.isAfter(_now().toUtc())) {
        await _clearStoredSession();
        _setUnauthenticated();
      } else {
        _role = _roleFromToken(session.token);
        _status = AuthStatus.authenticated;
      }
    } catch (_) {
      await _clearStoredSession();
      _setUnauthenticated();
    } finally {
      if (_status == AuthStatus.initializing) {
        _setUnauthenticated();
      }
      notifyListeners();
    }
  }

  Future<void> login({required String email, required String password}) async {
    await _authenticate(
      () => authApi.login(email: _normalizeEmail(email), password: password),
    );
  }

  Future<void> register({
    required String name,
    required String email,
    required String password,
  }) async {
    await _authenticate(
      () => authApi.register(
        name: name.trim(),
        email: _normalizeEmail(email),
        password: password,
      ),
    );
  }

  Future<void> _authenticate(Future<AuthResponse> Function() request) async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    try {
      final response = await request();
      final expiresAt = _now().toUtc().add(
        Duration(seconds: response.expiresIn),
      );
      await sessionStore.write(
        StoredSession(token: response.accessToken, expiresAt: expiresAt),
      );
      _role = response.user.role.trim().toUpperCase();
      _status = AuthStatus.authenticated;
    } on ApiException catch (exception) {
      _errorMessage = exception.message;
    } on FormatException {
      _errorMessage = 'The server returned an invalid response.';
    } on PlatformException {
      _errorMessage = 'Unable to access secure session storage.';
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> logout() async {
    _errorMessage = null;
    try {
      await sessionStore.clear();
    } on PlatformException {
      _errorMessage = 'Unable to clear secure session storage.';
    } finally {
      _setUnauthenticated();
      notifyListeners();
    }
  }

  void handleUnauthorized() {
    _setUnauthenticated();
    notifyListeners();
  }

  void clearError() {
    _errorMessage = null;
    notifyListeners();
  }

  void _setUnauthenticated() {
    _status = AuthStatus.unauthenticated;
    _role = null;
  }

  Future<void> _clearStoredSession() async {
    try {
      await sessionStore.clear().timeout(const Duration(seconds: 5));
    } catch (_) {}
  }

  String _roleFromToken(String token) {
    final parts = token.split('.');
    if (parts.length != 3 || parts[1].isEmpty) {
      throw const FormatException('Invalid saved token.');
    }
    final payload = jsonDecode(
      utf8.decode(base64Url.decode(base64Url.normalize(parts[1]))),
    );
    if (payload is! Map<String, dynamic>) {
      throw const FormatException('Invalid saved token payload.');
    }

    final roles = payload['roles'];
    if (roles is! List || roles.length != 1 || roles.single is! String) {
      throw const FormatException('Saved token has no recognizable role.');
    }
    final role = (roles.single as String).replaceFirst('ROLE_', '');
    if (!const {'STUDENT', 'TEACHER', 'ADMIN'}.contains(role)) {
      throw const FormatException('Saved token has no recognizable role.');
    }
    return role;
  }

  String _normalizeEmail(String email) => email.trim().toLowerCase();

  @override
  void dispose() {
    authApi.close();
    super.dispose();
  }
}
