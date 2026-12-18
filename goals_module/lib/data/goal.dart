/// A savings goal, mirroring one row of `public.goals`.
class Goal {
  const Goal({
    required this.id,
    required this.title,
    required this.targetAmount,
    this.description = '',
    this.currentAmount = 0,
    this.deadline,
    this.icon,
    this.color,
    this.category,
  });

  final int id;
  final String title;
  final String description;
  final double targetAmount;
  final double currentAmount;
  final DateTime? deadline;

  /// Icon key, e.g. `laptop`.
  final String? icon;

  /// Hex color, e.g. `#4CAF50`.
  final String? color;
  final String? category;

  /// Saved fraction from 0 to 1, ready for a `LinearProgressIndicator`.
  double get progress => (currentAmount / targetAmount).clamp(0.0, 1.0);

  bool get isTargetReached => currentAmount >= targetAmount;

  bool get isTargetExceeded => currentAmount > targetAmount;

  /// Amount saved beyond the target, or 0.
  double get excessAmount =>
      isTargetExceeded ? currentAmount - targetAmount : 0;

  factory Goal.fromJson(Map<String, dynamic> json) {
    final deadline = json['deadline'] as String?;
    return Goal(
      id: json['goal_id'] as int,
      title: json['title'] as String,
      description: json['description'] as String? ?? '',
      targetAmount: (json['target_amount'] as num).toDouble(),
      currentAmount: (json['current_amount'] as num? ?? 0).toDouble(),
      deadline: deadline == null ? null : DateTime.parse(deadline),
      icon: json['icon'] as String?,
      color: json['color'] as String?,
      category: json['category'] as String?,
    );
  }
}

/// The editable fields of a goal, used to create or update one.
///
/// The saved amount is deliberately missing: it only changes through
/// `GoalRepository.contribute` and `GoalRepository.withdraw`.
class GoalDraft {
  const GoalDraft({
    required this.title,
    required this.targetAmount,
    this.description = '',
    this.deadline,
    this.icon,
    this.color,
    this.category,
  });

  final String title;
  final String description;
  final double targetAmount;
  final DateTime? deadline;
  final String? icon;
  final String? color;
  final String? category;

  /// Nulls are sent on purpose, so that an update can clear a field.
  Map<String, dynamic> toJson() => {
    'title': title.trim(),
    'description': description.trim(),
    'target_amount': targetAmount,
    'deadline': deadline == null ? null : formatDate(deadline!),
    'icon': icon,
    'color': color,
    'category': category,
  };
}

/// Formats [date] as `YYYY-MM-DD`, the format the database expects.
String formatDate(DateTime date) =>
    '${date.year.toString().padLeft(4, '0')}-'
    '${date.month.toString().padLeft(2, '0')}-'
    '${date.day.toString().padLeft(2, '0')}';

/// Formats [time] as `HH:mm`, the format the database expects.
String formatTime(DateTime time) =>
    '${time.hour.toString().padLeft(2, '0')}:'
    '${time.minute.toString().padLeft(2, '0')}';
