import 'dart:async';

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../models/class_session.dart';
import '../models/course.dart';
import '../providers/student_provider.dart';
import '../widgets/local_date_time.dart';
import 'mark_attendance_screen.dart';

class CourseDetailScreen extends StatefulWidget {
  const CourseDetailScreen({super.key, required this.course});

  final Course course;

  @override
  State<CourseDetailScreen> createState() => _CourseDetailScreenState();
}

class _CourseDetailScreenState extends State<CourseDetailScreen> {
  Timer? _activeSessionRefresh;
  DateTime? _nextActiveBoundary;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) {
        unawaited(
          context.read<StudentProvider>().loadSessions(widget.course.id),
        );
      }
    });
  }

  @override
  void dispose() {
    _activeSessionRefresh?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final student = context.watch<StudentProvider>();
    final sessions = student.sessionsByCourse[widget.course.id] ?? const [];
    final isLoading = student.loadingSessionCourseIds.contains(
      widget.course.id,
    );
    final sessionsError = student.sessionErrorsByCourse[widget.course.id];
    _scheduleActiveBoundaryRefresh(sessions);
    return Scaffold(
      appBar: AppBar(title: Text(widget.course.name)),
      body: RefreshIndicator(
        onRefresh: () =>
            context.read<StudentProvider>().loadSessions(widget.course.id),
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.all(16),
          children: [
            Text(
              widget.course.code,
              style: Theme.of(context).textTheme.titleMedium,
            ),
            const SizedBox(height: 12),
            if (isLoading)
              const Center(
                child: Padding(
                  padding: EdgeInsets.all(24),
                  child: CircularProgressIndicator(),
                ),
              )
            else if (sessionsError != null)
              _Message(message: sessionsError, icon: Icons.cloud_off)
            else if (sessions.isEmpty)
              const _Message(
                message: 'There are no sessions for this course yet.',
                icon: Icons.event_busy,
              )
            else
              for (final session in sessions) _SessionCard(session: session),
          ],
        ),
      ),
    );
  }

  void _scheduleActiveBoundaryRefresh(List<ClassSession> sessions) {
    final now = DateTime.now();
    final boundaries =
        sessions
            .expand((session) => [session.startsAt, session.endsAt])
            .where((boundary) => boundary.isAfter(now))
            .toList()
          ..sort();
    final nextBoundary = boundaries.isEmpty ? null : boundaries.first;
    if (nextBoundary == _nextActiveBoundary) return;

    _activeSessionRefresh?.cancel();
    _nextActiveBoundary = nextBoundary;
    if (nextBoundary == null) return;
    _activeSessionRefresh = Timer(nextBoundary.difference(now), () {
      _nextActiveBoundary = null;
      if (mounted) setState(() {});
    });
  }
}

class _SessionCard extends StatelessWidget {
  const _SessionCard({required this.session});

  final ClassSession session;

  @override
  Widget build(BuildContext context) {
    final active = session.isActiveAt(DateTime.now());
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(session.title, style: Theme.of(context).textTheme.titleMedium),
            const SizedBox(height: 8),
            Text('Starts: ${formatLocalDateTime(context, session.startsAt)}'),
            Text('Ends: ${formatLocalDateTime(context, session.endsAt)}'),
            if (active) ...[
              const SizedBox(height: 12),
              FilledButton.icon(
                onPressed: () => Navigator.of(context).push(
                  MaterialPageRoute<void>(
                    builder: (_) => MarkAttendanceScreen(session: session),
                  ),
                ),
                icon: const Icon(Icons.qr_code_scanner),
                label: const Text('Mark attendance'),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _Message extends StatelessWidget {
  const _Message({required this.message, required this.icon});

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
