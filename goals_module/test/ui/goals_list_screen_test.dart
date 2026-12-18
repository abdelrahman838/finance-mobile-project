import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/fake_goal_repository.dart';
import 'package:goals_module/data/goal.dart';
import 'package:goals_module/data/goal_failure.dart';
import 'package:goals_module/data/goal_repository.dart';
import 'package:goals_module/data/goal_transaction.dart';
import 'package:goals_module/ui/screens/goals_list_screen.dart';

import 'test_helpers.dart';

void main() {
  testWidgets('shows totals and every goal', (tester) async {
    usePhoneScreen(tester);
    await tester.pumpWidget(
      themed(GoalsListScreen(repository: FakeGoalRepository())),
    );
    await settle(tester);

    expect(find.text(r'$1,600.00'), findsOneWidget);
    expect(find.text('1 of 3 goals completed'), findsOneWidget);
    expect(find.text(r'$2,500'), findsOneWidget);
    expect(find.text('New Laptop'), findsOneWidget);
    expect(find.text('Summer Trip'), findsOneWidget);
    expect(find.text('Emergency Fund'), findsOneWidget);
    expect(find.textContaining(r'exceeded by $150.00'), findsOneWidget);
  });

  testWidgets('shows the empty state when there are no goals', (tester) async {
    usePhoneScreen(tester);
    final repository = FakeGoalRepository(delay: Duration.zero);
    // Real async: timers inside testWidgets only fire when pumped.
    await tester.runAsync(() async {
      for (final goal in await repository.getGoals()) {
        await repository.deleteWithRefund(goal.id);
      }
    });
    await tester.pumpWidget(themed(GoalsListScreen(repository: repository)));
    await settle(tester);

    expect(find.text('No goals yet'), findsNWidgets(2));
    expect(find.text('Tap + to start saving for something.'), findsOneWidget);
  });

  testWidgets('shows the failure and retries', (tester) async {
    usePhoneScreen(tester);
    final repository = _FlakyRepository();
    await tester.pumpWidget(themed(GoalsListScreen(repository: repository)));
    await settle(tester);

    expect(
      find.text(const GoalFailure(GoalFailureType.network).message),
      findsOneWidget,
    );

    await tester.tap(find.text('Retry'));
    await settle(tester);

    expect(find.text('New Laptop'), findsOneWidget);
  });

  group('sortGoals', () {
    Goal goal(int id, {double saved = 0, DateTime? deadline}) => Goal(
      id: id,
      title: 'Goal $id',
      targetAmount: 100,
      currentAmount: saved,
      deadline: deadline,
    );

    test('puts unfinished goals with the soonest deadline first', () {
      final sorted = sortGoals([
        goal(1, saved: 100),
        goal(2),
        goal(3, deadline: DateTime(2027, 5)),
        goal(4, deadline: DateTime(2027, 1)),
      ]);
      expect(sorted.map((goal) => goal.id), [4, 3, 2, 1]);
    });

    test('keeps the original order for ties', () {
      final sorted = sortGoals([goal(5), goal(6), goal(7)]);
      expect(sorted.map((goal) => goal.id), [5, 6, 7]);
    });
  });
}

/// Fails the first call to [getGoals], then behaves like the fake.
class _FlakyRepository implements GoalRepository {
  final _fake = FakeGoalRepository(delay: Duration.zero);
  var _failed = false;

  @override
  Future<List<Goal>> getGoals() async {
    if (!_failed) {
      _failed = true;
      throw const GoalFailure(GoalFailureType.network);
    }
    return _fake.getGoals();
  }

  @override
  Future<double> getBalance() => _fake.getBalance();

  @override
  Future<Goal> contribute(int goalId, double amount) =>
      _fake.contribute(goalId, amount);

  @override
  Future<Goal> createGoal(GoalDraft draft) => _fake.createGoal(draft);

  @override
  Future<double> deleteWithRefund(int goalId) => _fake.deleteWithRefund(goalId);

  @override
  Future<List<GoalTransaction>> history(int goalId) => _fake.history(goalId);

  @override
  Future<Goal> updateGoal(int goalId, GoalDraft draft) =>
      _fake.updateGoal(goalId, draft);

  @override
  Future<Goal> withdraw(int goalId, double amount) =>
      _fake.withdraw(goalId, amount);
}
