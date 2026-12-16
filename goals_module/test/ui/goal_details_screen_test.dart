import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/fake_goal_repository.dart';
import 'package:goals_module/data/goal.dart';
import 'package:goals_module/data/goal_failure.dart';
import 'package:goals_module/ui/screens/goal_details_screen.dart';
import 'package:goals_module/ui/screens/goals_list_screen.dart';
import 'package:material_ui/material_ui.dart';

import 'test_helpers.dart';

void main() {
  late FakeGoalRepository repository;
  late Goal laptop; // $450 of $1,200
  late Goal trip; // $0 of $3,000

  Future<void> openDetails(WidgetTester tester, Goal goal) async {
    usePhoneScreen(tester);
    repository = FakeGoalRepository(delay: Duration.zero);
    final goals = (await tester.runAsync(repository.getGoals))!;
    laptop = goals.firstWhere((goal) => goal.title == 'New Laptop');
    trip = goals.firstWhere((goal) => goal.title == 'Summer Trip');
    final start = goal.title == 'Summer Trip' ? trip : laptop;
    await tester.pumpWidget(
      themed(GoalDetailsScreen(repository: repository, goal: start)),
    );
    await settle(tester);
  }

  Future<void> moveMoney(
    WidgetTester tester,
    String button,
    String amount,
  ) async {
    final finder = find.byKey(ValueKey(button));
    await tester.ensureVisible(finder);
    await tester.tap(finder);
    await tester.pumpAndSettle();
    await tester.enterText(
      find.byKey(const ValueKey('money_amount_input')),
      amount,
    );
    await tester.pump();
    await tester.tap(find.byKey(const ValueKey('confirm_money_button')));
    await settle(tester);
  }

  Goal placeholder(String title) => Goal(id: -1, title: title, targetAmount: 1);

  testWidgets('shows progress, details and an empty history', (tester) async {
    await openDetails(tester, placeholder('New Laptop'));

    expect(find.text('37%'), findsOneWidget);
    expect(find.textContaining(r'$750.00 to go'), findsOneWidget);
    expect(find.text('Tech'), findsOneWidget);
    await tester.scrollUntilVisible(find.text('No activity yet'), 300);
    expect(find.text('No activity yet'), findsOneWidget);
  });

  testWidgets('adding money updates the goal and the history', (tester) async {
    await openDetails(tester, placeholder('New Laptop'));

    await moveMoney(tester, 'add_money_button', '100');

    expect(find.text(r'Added $100.00 to New Laptop'), findsOneWidget);
    expect(find.text('45%'), findsOneWidget);
    await tester.scrollUntilVisible(find.text('Added to goal'), 300);
    expect(find.text(r'-$100.00'), findsOneWidget);
  });

  testWidgets('reaching the target is celebrated', (tester) async {
    await openDetails(tester, placeholder('New Laptop'));

    await moveMoney(tester, 'add_money_button', '750');

    expect(find.textContaining('Goal reached!'), findsWidgets);
    expect(find.text('100%'), findsOneWidget);
  });

  testWidgets('the sheet stops amounts above the balance', (tester) async {
    await openDetails(tester, placeholder('New Laptop'));

    await moveMoney(tester, 'add_money_button', '9000');

    expect(find.text(r'You only have $2,500 available.'), findsOneWidget);
    expect(find.text('37%'), findsOneWidget);
  });

  testWidgets('withdrawing is disabled for an empty goal', (tester) async {
    await openDetails(tester, placeholder('Summer Trip'));

    final withdraw = tester.widget<OutlinedButton>(
      find.descendant(
        of: find.byKey(const ValueKey('withdraw_button')),
        matching: find.byType(OutlinedButton),
      ),
    );
    expect(withdraw.onPressed, isNull);
  });

  testWidgets('withdrawing moves money back', (tester) async {
    await openDetails(tester, placeholder('New Laptop'));

    await moveMoney(tester, 'withdraw_button', '50');

    expect(find.text(r'Withdrew $50.00 from New Laptop'), findsOneWidget);
    await tester.scrollUntilVisible(find.text('Withdrawn'), 300);
    expect(find.text(r'+$50.00'), findsOneWidget);
  });

  testWidgets('server errors show inside the sheet', (tester) async {
    await openDetails(tester, placeholder('New Laptop'));
    // Spend the balance behind the screen's back, so only the server knows.
    await tester.runAsync(() => repository.contribute(trip.id, 2500));

    await moveMoney(tester, 'add_money_button', '10');

    expect(
      find.text(const GoalFailure(GoalFailureType.insufficientBalance).message),
      findsOneWidget,
    );
  });

  testWidgets('deleting refunds and returns to the list', (tester) async {
    usePhoneScreen(tester);
    repository = FakeGoalRepository(delay: Duration.zero);
    await tester.pumpWidget(themed(GoalsListScreen(repository: repository)));
    await settle(tester);

    await tester.tap(find.text('New Laptop'));
    await settle(tester);
    await tester.tap(find.byKey(const ValueKey('goal_menu')));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Delete goal'));
    await tester.pumpAndSettle();

    expect(find.textContaining(r'$450.00 saved will be returned'), findsOne);
    await tester.tap(find.byKey(const ValueKey('confirm_delete_button')));
    await settle(tester);

    expect(find.text(r'Goal deleted · $450.00 refunded'), findsOneWidget);
    expect(find.text('New Laptop'), findsNothing);
    expect(find.text('Summer Trip'), findsOneWidget);
  });
}
