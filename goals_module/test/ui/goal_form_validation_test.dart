import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/ui/screens/goal_form/goal_form_validation.dart';

void main() {
  test('title is required and limited', () {
    expect(validateGoalTitle('  '), 'Please enter a title');
    expect(validateGoalTitle('New bike'), isNull);
    expect(validateGoalTitle('x' * 41), isNotNull);
  });

  test('amount must be a positive number with at most 2 decimals', () {
    expect(validateAmount(''), 'Enter an amount greater than 0');
    expect(validateAmount('0'), 'Enter an amount greater than 0');
    expect(validateAmount('.'), 'Enter an amount greater than 0');
    expect(validateAmount('12.345'), 'Use at most 2 decimals');
    expect(validateAmount('10000'), isNull);
    expect(validateAmount('12.5'), isNull);
  });

  group('deadline', () {
    final now = DateTime(2026, 12, 16);

    test('is optional', () {
      expect(validateDeadline(null, now: now), isNull);
    });

    test('cannot be in the past', () {
      expect(
        validateDeadline(DateTime(2026, 12, 15), now: now),
        "Deadline can't be in the past",
      );
      expect(validateDeadline(DateTime(2026, 12, 16), now: now), isNull);
    });

    test('an unchanged overdue deadline is allowed', () {
      final old = DateTime(2026, 1, 1);
      expect(validateDeadline(old, original: old, now: now), isNull);
    });
  });
}
