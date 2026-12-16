/// Money moved into or out of a goal: one row of `public.transactions`.
class GoalTransaction {
  const GoalTransaction({
    required this.id,
    required this.isContribution,
    required this.amount,
    required this.title,
    required this.date,
    required this.time,
  });

  final int id;

  /// True when money went into the goal, false when it was withdrawn.
  final bool isContribution;

  /// Always positive. Use [isContribution] for the direction.
  final double amount;
  final String title;
  final DateTime date;

  /// `HH:mm`
  final String time;

  factory GoalTransaction.fromJson(Map<String, dynamic> json) {
    return GoalTransaction(
      id: json['transaction_id'] as int,
      // A contribution is an expense from the main balance.
      isContribution: json['type'] == 'EXPENSE',
      amount: (json['amount'] as num).toDouble(),
      title: json['title'] as String,
      date: DateTime.parse(json['date'] as String),
      time: json['time'] as String,
    );
  }
}
