import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import 'session_storage.dart';

class ApiException implements Exception {
  const ApiException(this.message);

  final String message;

  @override
  String toString() => message;
}

class ApiClient {
  ApiClient({
    required String baseUrl,
    required this.sessionStore,
    required this.onUnauthorized,
    http.Client? client,
  }) : _baseUrl = baseUrl.replaceFirst(RegExp(r'/+$'), ''),
       _client = client ?? http.Client();

  final String _baseUrl;
  final SessionStore sessionStore;
  final void Function() onUnauthorized;
  final http.Client _client;

  Future<Map<String, dynamic>> postJson(
    String path, {
    required Map<String, Object?> body,
  }) async {
    final storedSession = await sessionStore.read();
    final headers = <String, String>{'Content-Type': 'application/json'};
    if (storedSession != null &&
        storedSession.expiresAt.isAfter(DateTime.now().toUtc())) {
      headers['Authorization'] = 'Bearer ${storedSession.token}';
    }

    late final http.Response response;
    try {
      response = await _client
          .post(
            Uri.parse('$_baseUrl/$path'),
            headers: headers,
            body: jsonEncode(body),
          )
          .timeout(const Duration(seconds: 15));
    } on http.ClientException {
      throw const ApiException('Unable to connect to the server.');
    } on TimeoutException {
      throw const ApiException('The server request timed out.');
    }

    if (response.statusCode == 401) {
      try {
        await sessionStore.clear();
      } finally {
        onUnauthorized();
      }
    }

    Object? decodedBody;
    if (response.body.isNotEmpty) {
      try {
        decodedBody = jsonDecode(response.body);
      } on FormatException {
        if (response.statusCode >= 200 && response.statusCode < 300) {
          throw const ApiException('The server returned an invalid response.');
        }
      }
    }

    if (response.statusCode < 200 || response.statusCode >= 300) {
      final error =
          decodedBody is Map<String, dynamic> && decodedBody['error'] is String
          ? decodedBody['error'] as String
          : 'Request failed. Please try again.';
      throw ApiException(error);
    }

    if (decodedBody is! Map<String, dynamic>) {
      throw const ApiException('The server returned an invalid response.');
    }
    return decodedBody;
  }

  void close() {
    _client.close();
  }
}
