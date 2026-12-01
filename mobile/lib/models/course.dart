class Course {
  const Course({
    required this.id,
    required this.code,
    required this.name,
    required this.teacherId,
  });

  final String id;
  final String code;
  final String name;
  final String teacherId;

  factory Course.fromJson(Map<String, dynamic> json) {
    final id = json['id'];
    final code = json['code'];
    final name = json['name'];
    final teacherId = json['teacherId'];
    if (id is! String ||
        code is! String ||
        name is! String ||
        teacherId is! String) {
      throw const FormatException('Invalid course response.');
    }
    return Course(id: id, code: code, name: name, teacherId: teacherId);
  }
}
