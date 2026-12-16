/// Formatting that matches `formatMoney` and `relativeDate` in the Kotlin
/// `DashboardScreen.kt`.
library;

const _months = [
  'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', //
  'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec',
];

/// `$84.20`, or `$4,820` for whole amounts of 1,000 and more.
///
/// [withCents] forces cents on or off.
String formatMoney(double amount, {bool? withCents}) {
  final cents = (amount.abs() * 100).round();
  final showCents = withCents ?? !(cents >= 100000 && cents % 100 == 0);
  final whole = _group(showCents ? cents ~/ 100 : (cents / 100).round());
  final sign = amount < 0 && cents != 0 ? '-' : '';
  final fraction = showCents
      ? '.${(cents % 100).toString().padLeft(2, '0')}'
      : '';
  return '$sign\$$whole$fraction';
}

/// Splits [amount] into `$4,820` and `.42` for the big header amount.
({String whole, String cents}) splitMoney(double amount) {
  final cents = (amount.abs() * 100).round();
  final sign = amount < 0 && cents != 0 ? '-' : '';
  return (
    whole: '$sign\$${_group(cents ~/ 100)}',
    cents: '.${(cents % 100).toString().padLeft(2, '0')}',
  );
}

String _group(int value) {
  final digits = value.toString();
  final buffer = StringBuffer();
  for (var i = 0; i < digits.length; i++) {
    if (i > 0 && (digits.length - i) % 3 == 0) buffer.write(',');
    buffer.write(digits[i]);
  }
  return buffer.toString();
}

/// Parses user input such as `12.5` into an amount, or null when invalid.
double? parseAmount(String text) {
  final value = double.tryParse(text.trim());
  if (value == null || value.isNaN || value.isInfinite) return null;
  return value;
}

/// `1200` or `12.5`: an amount as the user would type it.
String amountText(double amount) {
  final fixed = amount.toStringAsFixed(2);
  if (fixed.endsWith('.00')) return fixed.substring(0, fixed.length - 3);
  if (fixed.endsWith('0')) return fixed.substring(0, fixed.length - 1);
  return fixed;
}

/// `Mar 4` this year, `Mar 4, 2027` otherwise.
String formatShortDate(DateTime date, {DateTime? now}) {
  final today = now ?? DateTime.now();
  final short = '${_months[date.month - 1]} ${date.day}';
  return date.year == today.year ? short : '$short, ${date.year}';
}

/// `Today`, `Yesterday`, or a short date.
String formatRelativeDate(DateTime date, {DateTime? now}) {
  final today = _dateOnly(now ?? DateTime.now());
  final days = today.difference(_dateOnly(date)).inDays;
  if (days == 0) return 'Today';
  if (days == 1) return 'Yesterday';
  return formatShortDate(date, now: today);
}

/// How far away a goal's deadline is, e.g. `12 days left`.
String deadlineStatus(DateTime? deadline, {DateTime? now}) {
  if (deadline == null) return 'No deadline';
  final days = _dateOnly(deadline)
      .difference(_dateOnly(now ?? DateTime.now()))
      .inDays;
  if (days == 0) return 'Due today';
  if (days == 1) return '1 day left';
  if (days > 1) return '$days days left';
  if (days == -1) return 'Overdue by 1 day';
  return 'Overdue by ${-days} days';
}

bool isOverdue(DateTime? deadline, {DateTime? now}) =>
    deadline != null &&
    _dateOnly(deadline).isBefore(_dateOnly(now ?? DateTime.now()));

/// `45%`, capped only by the real numbers, so an exceeded goal shows `112%`.
String formatPercent(double current, double target) {
  if (target <= 0) return '0%';
  return '${(current / target * 100).floor()}%';
}

DateTime _dateOnly(DateTime date) => DateTime(date.year, date.month, date.day);
