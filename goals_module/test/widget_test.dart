import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/fake_goal_repository.dart';
import 'package:goals_module/main.dart';

void main() {
  testWidgets('lists the goals from the repository', (tester) async {
    await tester.pumpWidget(GoalsApp(repository: FakeGoalRepository()));
    await tester.pumpAndSettle();

    expect(find.text('Goals'), findsOneWidget);
    expect(find.text('New Laptop'), findsOneWidget);
  });
}
