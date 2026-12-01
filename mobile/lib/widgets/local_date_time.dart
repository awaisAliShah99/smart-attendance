import 'package:flutter/material.dart';

String formatLocalDateTime(BuildContext context, DateTime value) {
  final localValue = value.toLocal();
  final date = MaterialLocalizations.of(context).formatFullDate(localValue);
  final time = MaterialLocalizations.of(context)
      .formatTimeOfDay(TimeOfDay.fromDateTime(localValue));
  return '$date, $time';
}
