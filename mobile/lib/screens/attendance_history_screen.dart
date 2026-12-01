import 'dart:async';

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../models/student_attendance_report.dart';
import '../providers/student_provider.dart';
import '../widgets/local_date_time.dart';

class AttendanceHistoryScreen extends StatefulWidget {
  const AttendanceHistoryScreen({super.key});

  @override
  State<AttendanceHistoryScreen> createState() =>
      _AttendanceHistoryScreenState();
}

class _AttendanceHistoryScreenState extends State<AttendanceHistoryScreen> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) {
        unawaited(context.read<StudentProvider>().loadAttendanceHistory());
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final student = context.watch<StudentProvider>();
    final courses = student.attendanceReport?.courses ?? const [];
    return Scaffold(
      appBar: AppBar(title: const Text('Attendance history')),
      body: RefreshIndicator(
        onRefresh: context.read<StudentProvider>().loadAttendanceHistory,
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.all(16),
          children: [
            if (student.isLoadingHistory && student.attendanceReport == null)
              const Center(
                child: Padding(
                  padding: EdgeInsets.all(24),
                  child: CircularProgressIndicator(),
                ),
              )
            else if (student.historyError != null &&
                student.attendanceReport == null)
              _HistoryMessage(
                message: student.historyError!,
                icon: Icons.cloud_off,
              )
            else if (courses.isEmpty)
              const _HistoryMessage(
                message: 'No attendance history yet. Enroll in a course to get started.',
                icon: Icons.history,
              )
            else ...[
              if (student.historyError != null)
                Padding(
                  padding: const EdgeInsets.only(bottom: 8),
                  child: Text(
                    student.historyError!,
                    style: TextStyle(
                      color: Theme.of(context).colorScheme.error,
                    ),
                  ),
                ),
              for (final course in courses)
                _CourseAttendanceCard(course: course),
            ],
          ],
        ),
      ),
    );
  }
}

class _CourseAttendanceCard extends StatelessWidget {
  const _CourseAttendanceCard({required this.course});

  final CourseAttendance course;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              course.courseName,
              style: Theme.of(context).textTheme.titleMedium,
            ),
            Text(course.courseCode),
            const SizedBox(height: 8),
            Text(
              '${course.attended} of ${course.totalEndedSessions} sessions attended',
            ),
            Text('Attendance: ${course.percentage.toStringAsFixed(1)}%'),
            const Divider(height: 24),
            Text(
              'Marked sessions',
              style: Theme.of(context).textTheme.titleSmall,
            ),
            if (course.markedSessions.isEmpty)
              const Padding(
                padding: EdgeInsets.only(top: 8),
                child: Text('No marked sessions yet.'),
              )
            else
              for (final session in course.markedSessions)
                ListTile(
                  contentPadding: EdgeInsets.zero,
                  title: Text(session.title),
                  subtitle: Text(
                    'Marked ${formatLocalDateTime(context, session.markedAt)}',
                  ),
                ),
          ],
        ),
      ),
    );
  }
}

class _HistoryMessage extends StatelessWidget {
  const _HistoryMessage({required this.message, required this.icon});

  final String message;
  final IconData icon;

  @override
  Widget build(BuildContext context) => Padding(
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
