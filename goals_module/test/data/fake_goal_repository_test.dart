import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/fake_goal_repository.dart';
import 'package:goals_module/data/goal.dart';
import 'package:goals_module/data/goal_failure.dart';

Matcher throwsFailure(GoalFailureType type) =>
    throwsA(isA<GoalFailure>().having((f) => f.type, 'type', type));

void main() {
  late FakeGoalRepository repository;
  late Goal goal;

  setUp(() async {
    repository = FakeGoalRepository(delay: Duration.zero, balance: 100);
    goal = await repository.createGoal(
      const GoalDraft(title: 'Bike', targetAmount: 80),
    );
  });

  test(
    'contributing moves money out of the balance and into history',
    () async {
      final updated = await repository.contribute(goal.id, 60);

      expect(updated.currentAmount, 60);
      expect(await repository.getBalance(), 40);
      expect((await repository.history(goal.id)).single.isContribution, isTrue);
    },
  );

  test('withdrawing and deleting return money to the balance', () async {
    await repository.contribute(goal.id, 60);
    await repository.withdraw(goal.id, 10);
    expect(await repository.getBalance(), 50);

    expect(await repository.deleteWithRefund(goal.id), 50);
    expect(await repository.getBalance(), 100);
  });

  test('rejects the same cases as the database', () async {
    await expectLater(
      repository.contribute(goal.id, 101),
      throwsFailure(GoalFailureType.insufficientBalance),
    );
    await expectLater(
      repository.withdraw(goal.id, 1),
      throwsFailure(GoalFailureType.insufficientGoalFunds),
    );
    await expectLater(
      repository.contribute(goal.id, 0),
      throwsFailure(GoalFailureType.invalidAmount),
    );
    await expectLater(
      repository.contribute(999, 1),
      throwsFailure(GoalFailureType.goalNotFound),
    );
  });

  test('editing a goal keeps its saved amount', () async {
    await repository.contribute(goal.id, 20);
    final updated = await repository.updateGoal(
      goal.id,
      const GoalDraft(title: 'Road bike', targetAmount: 90),
    );

    expect(updated.title, 'Road bike');
    expect(updated.currentAmount, 20);
  });
}
