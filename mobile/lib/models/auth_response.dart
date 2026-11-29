class AuthResponse {
  const AuthResponse({
    required this.accessToken,
    required this.tokenType,
    required this.expiresIn,
    required this.user,
  });

  final String accessToken;
  final String tokenType;
  final int expiresIn;
  final AuthUserSummary user;

  factory AuthResponse.fromJson(Map<String, dynamic> json) {
    final accessToken = json['accessToken'];
    final tokenType = json['tokenType'];
    final expiresIn = json['expiresIn'];
    final user = json['user'];

    if (accessToken is! String ||
        tokenType is! String ||
        expiresIn is! int ||
        expiresIn <= 0 ||
        user is! Map<String, dynamic>) {
      throw const FormatException('Invalid authentication response.');
    }

    return AuthResponse(
      accessToken: accessToken,
      tokenType: tokenType,
      expiresIn: expiresIn,
      user: AuthUserSummary.fromJson(user),
    );
  }
}

class AuthUserSummary {
  const AuthUserSummary({
    required this.id,
    required this.name,
    required this.email,
    required this.role,
  });

  final String id;
  final String name;
  final String email;
  final String role;

  factory AuthUserSummary.fromJson(Map<String, dynamic> json) {
    final id = json['id'];
    final name = json['name'];
    final email = json['email'];
    final role = json['role'];

    if (id is! String ||
        name is! String ||
        email is! String ||
        role is! String ||
        role.isEmpty) {
      throw const FormatException('Invalid authentication user response.');
    }

    return AuthUserSummary(id: id, name: name, email: email, role: role);
  }
}
