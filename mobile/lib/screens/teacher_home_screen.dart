import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../providers/auth_provider.dart';

class TeacherHomeScreen extends StatelessWidget {
  const TeacherHomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Teacher home'),
        actions: [
          TextButton(
            onPressed: context.read<AuthProvider>().logout,
            child: const Text('Log out'),
          ),
        ],
      ),
      body: const Center(child: Text('Welcome, teacher.')),
    );
  }
}
