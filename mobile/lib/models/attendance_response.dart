class AttendanceResponse {
  const AttendanceResponse({
    required this.id,
    required this.sessionId,
    required this.markedAt,
    required this.distanceMeters,
  });

  final String id;
  final String sessionId;
  final DateTime markedAt;
  final double distanceMeters;

  factory AttendanceResponse.fromJson(Map<String, dynamic> json) {
    final id = json['id'];
    final sessionId = json['sessionId'];
    final markedAt = json['markedAt'];
    final distanceMeters = json['distanceMeters'];
    if (id is! String ||
        sessionId is! String ||
        markedAt is! String ||
        distanceMeters is! num) {
      throw const FormatException('Invalid attendance response.');
    }
    try {
      return AttendanceResponse(
        id: id,
        sessionId: sessionId,
        markedAt: DateTime.parse(markedAt),
        distanceMeters: distanceMeters.toDouble(),
      );
    } on FormatException {
      throw const FormatException('Invalid attendance response.');
    }
  }
}
