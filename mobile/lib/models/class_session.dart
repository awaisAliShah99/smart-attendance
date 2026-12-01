class ClassSession {
  const ClassSession({
    required this.id,
    required this.courseId,
    required this.title,
    required this.startsAt,
    required this.endsAt,
    required this.latitude,
    required this.longitude,
    required this.radiusMeters,
  });

  final String id;
  final String courseId;
  final String title;
  final DateTime startsAt;
  final DateTime endsAt;
  final double latitude;
  final double longitude;
  final int radiusMeters;

  bool isActiveAt(DateTime now) =>
      !now.isBefore(startsAt) && !now.isAfter(endsAt);

  factory ClassSession.fromJson(Map<String, dynamic> json) {
    final id = json['id'];
    final courseId = json['courseId'];
    final title = json['title'];
    final startsAt = json['startsAt'];
    final endsAt = json['endsAt'];
    final latitude = json['latitude'];
    final longitude = json['longitude'];
    final radiusMeters = json['radiusMeters'];
    if (id is! String ||
        courseId is! String ||
        title is! String ||
        startsAt is! String ||
        endsAt is! String ||
        latitude is! num ||
        longitude is! num ||
        radiusMeters is! int) {
      throw const FormatException('Invalid class session response.');
    }
    try {
      return ClassSession(
        id: id,
        courseId: courseId,
        title: title,
        startsAt: DateTime.parse(startsAt),
        endsAt: DateTime.parse(endsAt),
        latitude: latitude.toDouble(),
        longitude: longitude.toDouble(),
        radiusMeters: radiusMeters,
      );
    } on FormatException {
      throw const FormatException('Invalid class session response.');
    }
  }
}
