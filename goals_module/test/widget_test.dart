import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/fake_goal_repository.dart';
import 'package:goals_module/main.dart';
import 'package:material_ui/material_ui.dart';

void main() {
  testWidgets('lists the goals from the repository', (tester) async {
    // A typical phone screen, so the list below the header is built.
    tester.view.physicalSize = const Size(1080, 2400);
    tester.view.devicePixelRatio = 2.625;
    addTearDown(tester.view.reset);

    await tester.pumpWidget(GoalsApp(repository: FakeGoalRepository()));
    // Wait out the fake repository's delay; the loading skeleton is static.
    await tester.pump(const Duration(seconds: 1));
    await tester.pumpAndSettle();

    expect(find.text('Goals'), findsOneWidget);
    expect(find.text('New Laptop'), findsOneWidget);
  });
}
