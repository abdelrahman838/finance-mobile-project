import '../../format.dart';

const maxGoalTitleLength = 40;

/// Error for the title field, or null when it is fine.
String? validateGoalTitle(String text) {
  final title = text.trim();
  if (title.isEmpty) return 'Please enter a title';
  if (title.length > maxGoalTitleLength) {
    return 'Keep the title under $maxGoalTitleLength characters';
  }
  return null;
}

/// Error for an amount field, or null when it is fine.
String? validateAmount(String text) {
  final value = parseAmount(text);
  if (value == null || value <= 0) return 'Enter an amount greater than 0';
  final decimals = text.contains('.') ? text.trim().split('.').last.length : 0;
  if (decimals > 2) return 'Use at most 2 decimals';
  if (value >= 1e12) return 'That amount is too large';
  return null;
}

/// Error for the deadline, or null when it is fine.
///
/// A deadline that is already in the past is allowed when it is unchanged
/// ([original]), so an overdue goal can still be edited.
String? validateDeadline(
  DateTime? deadline, {
  DateTime? original,
  DateTime? now,
}) {
  if (deadline == null) return null;
  if (original != null && _sameDay(deadline, original)) return null;
  if (isOverdue(deadline, now: now)) return "Deadline can't be in the past";
  return null;
}

bool _sameDay(DateTime a, DateTime b) =>
    a.year == b.year && a.month == b.month && a.day == b.day;
