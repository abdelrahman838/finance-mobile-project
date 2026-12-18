import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/fake_goal_repository.dart';
import 'package:goals_module/ui/screens/goal_details_screen.dart';
import 'package:goals_module/ui/screens/goal_form_screen.dart';
import 'package:goals_module/ui/screens/goals_list_screen.dart';
import 'package:goals_module/ui/theme/app_theme.dart';
import 'package:material_ui/material_ui.dart';

import 'test_helpers.dart';

/// Every screen at 1.3x text size: any overflow fails the test.
void main() {
  Widget large(Widget child) => MaterialApp(
    theme: appTheme,
    builder: (context, app) => MediaQuery(
      data: MediaQuery.of(context)
          .copyWith(textScaler: const TextScaler.linear(1.3)),
      child: app!,
    ),
    home: child,
  );

  testWidgets('goals list', (tester) async {
    usePhoneScreen(tester);
    await tester.pumpWidget(
      large(GoalsListScreen(repository: FakeGoalRepository())),
    );
    await settle(tester);
    expect(find.text('New Laptop'), findsOneWidget);
  });

  testWidgets('goal details', (tester) async {
    usePhoneScreen(tester);
    final repository = FakeGoalRepository(delay: Duration.zero);
    final goal = (await tester.runAsync(repository.getGoals))!.first;
    await tester.pumpWidget(
      large(GoalDetailsScreen(repository: repository, goal: goal)),
    );
    await settle(tester);
    expect(find.text('Add money'), findsOneWidget);
  });

  testWidgets('goal form', (tester) async {
    usePhoneScreen(tester);
    await tester.pumpWidget(
      large(GoalFormScreen(repository: FakeGoalRepository())),
    );
    await settle(tester);
    expect(find.text('New Goal'), findsOneWidget);
  });

  testWidgets('dark headers ask for light status bar icons', (tester) async {
    usePhoneScreen(tester);
    await tester.pumpWidget(
      themed(GoalsListScreen(repository: FakeGoalRepository())),
    );
    await settle(tester);
    final region = tester.widget<AnnotatedRegion<SystemUiOverlayStyle>>(
      find.byType(AnnotatedRegion<SystemUiOverlayStyle>).last,
    );
    expect(region.value.statusBarIconBrightness, Brightness.light);
  });
}
