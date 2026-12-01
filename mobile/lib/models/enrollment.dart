class Enrollment {
  const Enrollment({
    required this.id,
    required this.courseId,
    required this.studentId,
  });

  final String id;
  final String courseId;
  final String studentId;

  factory Enrollment.fromJson(Map<String, dynamic> json) {
    final id = json['id'];
    final courseId = json['courseId'];
    final studentId = json['studentId'];
    if (id is! String || courseId is! String || studentId is! String) {
      throw const FormatException('Invalid enrollment response.');
    }
    return Enrollment(id: id, courseId: courseId, studentId: studentId);
  }
}
