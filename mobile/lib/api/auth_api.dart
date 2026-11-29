import 'api_client.dart';
import '../models/auth_response.dart';

class AuthApi {
  const AuthApi(this._client);

  final ApiClient _client;

  Future<AuthResponse> login({
    required String email,
    required String password,
  }) async {
    final response = await _client.postJson(
      'api/auth/login',
      body: {'email': email, 'password': password},
    );
    return AuthResponse.fromJson(response);
  }

  Future<AuthResponse> register({
    required String name,
    required String email,
    required String password,
  }) async {
    final response = await _client.postJson(
      'api/auth/register',
      body: {'name': name, 'email': email, 'password': password},
    );
    return AuthResponse.fromJson(response);
  }

  void close() {
    _client.close();
  }
}
