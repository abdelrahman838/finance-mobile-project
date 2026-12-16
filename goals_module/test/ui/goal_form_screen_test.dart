import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/fake_goal_repository.dart';
import 'package:goals_module/data/goal.dart';
import 'package:goals_module/ui/format.dart';
import 'package:goals_module/ui/screens/goal_form_screen.dart';
import 'package:material_ui/material_ui.dart';

import 'test_helpers.dart';

void main() {
  /// Opens the form from a button so it can pop with a result.
  Future<List<Goal?>> openForm(
    WidgetTester tester,
    FakeGoalRepository repository, {
    Goal? goal,
  }) async {
    final results = <Goal?>[];
    await tester.pumpWidget(
      themed(
        Builder(
          builder: (context) => TextButton(
            onPressed: () async => results.add(
              await Navigator.push<Goal>(
                context,
                MaterialPageRoute(
                  builder: (_) =>
                      GoalFormScreen(repository: repository, goal: goal),
                ),
              ),
            ),
            child: const Text('open'),
          ),
        ),
      ),
    );
    await tester.tap(find.text('open'));
    await tester.pumpAndSettle();
    return results;
  }

  Future<void> tapSave(WidgetTester tester) async {
    final save = find.byKey(const ValueKey('save_goal_button'));
    // The form's ListView only builds the button once it is scrolled to.
    await tester.dragUntilVisible(
      save,
      find.byType(ListView),
      const Offset(0, -300),
    );
    await tester.pumpAndSettle();
    await tester.tap(save);
    await settle(tester);
  }

  testWidgets('shows errors for an empty form', (tester) async {
    usePhoneScreen(tester);
    final results = await openForm(tester, FakeGoalRepository());

    await tapSave(tester);

    expect(find.text('Please enter a title'), findsOneWidget);
    expect(find.text('Enter an amount greater than 0'), findsOneWidget);
    expect(results, isEmpty);
  });

  testWidgets('creates a goal and returns it', (tester) async {
    usePhoneScreen(tester);
    final repository = FakeGoalRepository(delay: Duration.zero);
    final results = await openForm(tester, repository);

    await tester.enterText(
      find.byKey(const ValueKey('goal_title_input')),
      'New Bike',
    );
    await tester.enterText(
      find.byKey(const ValueKey('goal_amount_input')),
      '850.5',
    );
    await tester.pump();
    // The preview follows the typing.
    expect(find.text('New Bike'), findsNWidgets(2));
    expect(find.text(r'$850.50'), findsOneWidget);

    final travel = find.byKey(const ValueKey('goal_category_Travel'));
    await tester.ensureVisible(travel);
    await tester.pumpAndSettle();
    await tester.tap(travel);
    await tapSave(tester);

    expect(results, hasLength(1));
    final created = results.single!;
    expect(created.title, 'New Bike');
    expect(created.targetAmount, 850.5);
    expect(created.category, 'Travel');
    expect(created.icon, 'flight');
    expect(created.currentAmount, 0);
  });

  testWidgets('the amount field ignores letters and a third decimal', (
    tester,
  ) async {
    usePhoneScreen(tester);
    await openForm(tester, FakeGoalRepository());
    final amount = find.byKey(const ValueKey('goal_amount_input'));

    await tester.enterText(amount, '12.34');
    await tester.enterText(amount, '12.345');
    await tester.enterText(amount, '12.3a');

    expect(tester.widget<TextField>(amount).controller!.text, '12.34');
  });

  testWidgets('edits a goal without touching the saved amount', (tester) async {
    usePhoneScreen(tester);
    final repository = FakeGoalRepository(delay: Duration.zero);
    final goal = (await tester.runAsync(repository.getGoals))!.first;
    final results = await openForm(tester, repository, goal: goal);

    expect(find.text('Edit Goal'), findsOneWidget);
    expect(find.textContaining('Saved so far: \$450.00'), findsOneWidget);

    await tester.enterText(
      find.byKey(const ValueKey('goal_amount_input')),
      '1500',
    );
    await tapSave(tester);

    final updated = results.single!;
    expect(updated.id, goal.id);
    expect(updated.targetAmount, 1500);
    expect(updated.currentAmount, goal.currentAmount);
  });

  test('amountText drops needless zeros', () {
    expect(amountText(1200), '1200');
    expect(amountText(12.5), '12.5');
    expect(amountText(12.25), '12.25');
  });
}
