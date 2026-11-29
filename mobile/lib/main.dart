import 'dart:async';

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'api/api_client.dart';
import 'api/auth_api.dart';
import 'api/session_storage.dart';
import 'config/api_config.dart';
import 'providers/auth_provider.dart';
import 'screens/auth_gate.dart';

void main() {
  final sessionStore = SecureSessionStore();
  late final AuthProvider authProvider;
  final apiClient = ApiClient(
    baseUrl: ApiConfig.baseUrl,
    sessionStore: sessionStore,
    onUnauthorized: () => authProvider.handleUnauthorized(),
  );
  authProvider = AuthProvider(
    authApi: AuthApi(apiClient),
    sessionStore: sessionStore,
  );
  unawaited(authProvider.initialize());
  runApp(MyApp(authProvider: authProvider));
}

class MyApp extends StatelessWidget {
  const MyApp({super.key, required this.authProvider});

  final AuthProvider authProvider;

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider<AuthProvider>.value(
      value: authProvider,
      child: MaterialApp(
        title: 'Smart Attendance',
        theme: ThemeData(
          colorScheme: ColorScheme.fromSeed(seedColor: Colors.indigo),
          useMaterial3: true,
        ),
        home: const AuthGate(),
      ),
    );
  }
}
