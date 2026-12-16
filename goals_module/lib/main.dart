import 'package:material_ui/material_ui.dart';

import 'data/fake_goal_repository.dart';
import 'data/goal_repository.dart';
import 'ui/screens/goals_list_screen.dart';
import 'ui/theme/app_theme.dart';

void main() => runApp(GoalsApp(repository: FakeGoalRepository()));

class GoalsApp extends StatelessWidget {
  const GoalsApp({super.key, required this.repository});

  final GoalRepository repository;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Goals',
      theme: appTheme,
      home: GoalsListScreen(repository: repository),
    );
  }
}
