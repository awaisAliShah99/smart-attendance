import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../providers/auth_provider.dart';

class StudentHomeScreen extends StatelessWidget {
  const StudentHomeScreen({super.key});

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Student home'),
        actions: [
          TextButton(
            onPressed: context.read<AuthProvider>().logout,
            child: const Text('Log out'),
          ),
        ],
      ),
      body: const Center(child: Text('Welcome, student.')),
    );
  }
}
