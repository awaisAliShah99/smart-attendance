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
    final studentProvider = context.read<StudentProvider>();
    final navigator = Navigator.of(context);
    final scaffoldMessenger = ScaffoldMessenger.of(context);
    final result = await showDialog<String>(
      context: context,
      barrierDismissible: false,
      builder: (_) => _EnrollWithCodeDialog(
        onSubmit: (courseCode) async {
          final error = await studentProvider.enrollWithCode(courseCode);
          return error ?? 'Enrolled in course.';
        },
      ),
    );
    if (!mounted || !navigator.mounted || result == null) return;
    scaffoldMessenger.showSnackBar(SnackBar(content: Text(result)));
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

class _EnrollWithCodeDialog extends StatefulWidget {
  const _EnrollWithCodeDialog({required this.onSubmit});

  final Future<String> Function(String courseCode) onSubmit;

  @override
  State<_EnrollWithCodeDialog> createState() => _EnrollWithCodeDialogState();
}

class _EnrollWithCodeDialogState extends State<_EnrollWithCodeDialog> {
  final TextEditingController _controller = TextEditingController();
  bool _isSubmitting = false;

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    if (_isSubmitting) return;
    final courseCode = _controller.text.trim();
    if (courseCode.isEmpty) return;

    final navigator = Navigator.of(context);
    setState(() => _isSubmitting = true);
    late final String result;
    try {
      result = await widget.onSubmit(courseCode);
    } finally {
      if (mounted) setState(() => _isSubmitting = false);
    }
    if (!mounted || !navigator.mounted) return;
    navigator.pop(result);
  }

  @override
  Widget build(BuildContext context) {
    return PopScope(
      canPop: !_isSubmitting,
      child: AlertDialog(
        title: const Text('Enroll with course code'),
        content: TextField(
          controller: _controller,
          autofocus: true,
          maxLength: 32,
          textCapitalization: TextCapitalization.characters,
          decoration: const InputDecoration(labelText: 'Course code'),
          onSubmitted: _isSubmitting ? null : (_) => _submit(),
        ),
        actions: [
          TextButton(
            onPressed: _isSubmitting ? null : () => Navigator.of(context).pop(),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: _isSubmitting ? null : _submit,
            child: _isSubmitting
                ? const SizedBox(
                    width: 18,
                    height: 18,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Text('Enroll'),
          ),
        ],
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
