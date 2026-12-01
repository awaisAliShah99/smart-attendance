import 'dart:async';

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../models/course.dart';
import '../providers/auth_provider.dart';
import '../providers/student_provider.dart';
import 'attendance_history_screen.dart';
import 'course_detail_screen.dart';

class StudentHomeScreen extends StatefulWidget {
  const StudentHomeScreen({super.key});

  @override
  State<StudentHomeScreen> createState() => _StudentHomeScreenState();
}

class _StudentHomeScreenState extends State<StudentHomeScreen> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) unawaited(context.read<StudentProvider>().loadCourses());
    });
  }

  Future<void> _enrollWithCode() async {
    final controller = TextEditingController();
    final courseCode = await showDialog<String>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Enroll with course code'),
        content: TextField(
          controller: controller,
          autofocus: true,
          maxLength: 32,
          textCapitalization: TextCapitalization.characters,
          decoration: const InputDecoration(labelText: 'Course code'),
          onSubmitted: (value) => Navigator.of(context).pop(value.trim()),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(context).pop(controller.text.trim()),
            child: const Text('Enroll'),
          ),
        ],
      ),
    );
    controller.dispose();
    if (!mounted || courseCode == null || courseCode.isEmpty) return;

    final error = await context.read<StudentProvider>().enrollWithCode(
      courseCode,
    );
    if (!mounted) return;
    ScaffoldMessenger.of(context)
        .showSnackBar(SnackBar(content: Text(error ?? 'Enrolled in course.')));
  }

  @override
  Widget build(BuildContext context) {
    final student = context.watch<StudentProvider>();
    return Scaffold(
      appBar: AppBar(
        title: const Text('My courses'),
        actions: [
          IconButton(
            tooltip: 'Attendance history',
            onPressed: () => Navigator.of(context).push(
              MaterialPageRoute<void>(
                builder: (_) => const AttendanceHistoryScreen(),
              ),
            ),
            icon: const Icon(Icons.history),
          ),
          TextButton(
            onPressed: context.read<AuthProvider>().logout,
            child: const Text('Log out'),
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: student.loadCourses,
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.all(16),
          children: [
            Align(
              alignment: Alignment.centerLeft,
              child: FilledButton.icon(
                onPressed: student.isEnrolling ? null : _enrollWithCode,
                icon: const Icon(Icons.add),
                label: const Text('Enroll with course code'),
              ),
            ),
            const SizedBox(height: 16),
            if (student.isLoadingCourses && student.courses.isEmpty)
              const Center(
                child: Padding(
                  padding: EdgeInsets.all(24),
                  child: CircularProgressIndicator(),
                ),
              )
            else if (student.coursesError != null && student.courses.isEmpty)
              _EmptyListMessage(
                message: student.coursesError!,
                icon: Icons.cloud_off,
              )
            else if (student.courses.isEmpty)
              const _EmptyListMessage(
                message: 'You are not enrolled in any courses yet. Enroll with a course code to get started.',
                icon: Icons.menu_book_outlined,
              )
            else ...[
              if (student.coursesError != null)
                Padding(
                  padding: const EdgeInsets.only(bottom: 8),
                  child: Text(
                    student.coursesError!,
                    style: TextStyle(
                      color: Theme.of(context).colorScheme.error,
                    ),
                  ),
                ),
              for (final course in student.courses) _CourseCard(course: course),
            ],
          ],
        ),
      ),
    );
  }
}

class _CourseCard extends StatelessWidget {
  const _CourseCard({required this.course});

  final Course course;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: ListTile(
        title: Text(course.name),
        subtitle: Text(course.code),
        trailing: const Icon(Icons.chevron_right),
        onTap: () => Navigator.of(context).push(
          MaterialPageRoute<void>(
            builder: (_) => CourseDetailScreen(course: course),
          ),
        ),
      ),
    );
  }
}

class _EmptyListMessage extends StatelessWidget {
  const _EmptyListMessage({required this.message, required this.icon});

  final String message;
  final IconData icon;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 48, horizontal: 16),
      child: Column(
        children: [
          Icon(icon, size: 40, color: Theme.of(context).colorScheme.outline),
          const SizedBox(height: 12),
          Text(message, textAlign: TextAlign.center),
        ],
      ),
    );
  }
}
