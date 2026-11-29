import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../providers/auth_provider.dart';
import 'login_screen.dart';
import 'student_home_screen.dart';
import 'teacher_home_screen.dart';
import 'unsupported_role_screen.dart';

class AuthGate extends StatelessWidget {
  const AuthGate({super.key});

  @override
  Widget build(BuildContext context) {
    return Consumer<AuthProvider>(
      builder: (context, auth, _) {
        if (auth.status == AuthStatus.initializing) {
          return const Scaffold(
            body: Center(child: CircularProgressIndicator()),
          );
        }
        if (auth.status == AuthStatus.error) {
          return Scaffold(
            body: Center(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(auth.errorMessage ?? 'Unable to restore the session.'),
                  const SizedBox(height: 12),
                  FilledButton(
                    onPressed: auth.initialize,
                    child: const Text('Try again'),
                  ),
                ],
              ),
            ),
          );
        }
        if (!auth.isAuthenticated) {
          return const LoginScreen();
        }
        return switch (auth.role) {
          'STUDENT' => const StudentHomeScreen(),
          'TEACHER' => const TeacherHomeScreen(),
          final role => UnsupportedRoleScreen(role: role ?? 'unknown'),
        };
      },
    );
  }
}
