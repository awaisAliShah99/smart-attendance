import 'dart:async';

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'api/api_client.dart';
import 'api/auth_api.dart';
import 'api/session_storage.dart';
import 'api/student_api.dart';
import 'config/api_config.dart';
import 'providers/auth_provider.dart';
import 'providers/student_provider.dart';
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
  final studentProvider = StudentProvider(StudentApi(apiClient));
  unawaited(authProvider.initialize());
  runApp(MyApp(authProvider: authProvider, studentProvider: studentProvider));
}

class MyApp extends StatelessWidget {
  const MyApp({
    super.key,
    required this.authProvider,
    required this.studentProvider,
  });

  final AuthProvider authProvider;
  final StudentProvider studentProvider;

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        ChangeNotifierProvider<AuthProvider>.value(value: authProvider),
        ChangeNotifierProvider<StudentProvider>.value(value: studentProvider),
      ],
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
