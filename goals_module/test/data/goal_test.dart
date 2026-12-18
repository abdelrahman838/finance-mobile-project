import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/goal.dart';

void main() {
  test('parses a database row, including whole-number amounts', () {
    final goal = Goal.fromJson({
      'goal_id': 7,
      'title': 'Laptop',
      'description': '',
      'target_amount': 1200,
      'current_amount': 300.5,
      'deadline': '2027-06-01',
      'icon': null,
      'color': '#3F51B5',
      'category': null,
    });

    expect(goal.id, 7);
    expect(goal.targetAmount, 1200.0);
    expect(goal.currentAmount, 300.5);
    expect(goal.deadline, DateTime(2027, 6, 1));
    expect(goal.icon, isNull);
  });

  test('progress stops at 1 and the excess is reported separately', () {
    const goal = Goal(
      id: 1,
      title: 'Fund',
      targetAmount: 100,
      currentAmount: 130,
    );

    expect(goal.progress, 1.0);
    expect(goal.isTargetExceeded, isTrue);
    expect(goal.excessAmount, 30);
  });

  test('draft sends trimmed text, a plain date and no saved amount', () {
    final json = GoalDraft(
      title: '  Trip ',
      targetAmount: 50,
      deadline: DateTime(2027, 1, 5),
    ).toJson();

    expect(json['title'], 'Trip');
    expect(json['deadline'], '2027-01-05');
    expect(json.containsKey('current_amount'), isFalse);
    expect(json.containsKey('category'), isTrue);
  });
}
