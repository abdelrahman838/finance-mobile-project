import 'package:material_ui/material_ui.dart';

import 'ui/screens/goals_list_screen.dart';
import 'ui/theme/app_theme.dart';

void main() => runApp(const GoalsApp());

class GoalsApp extends StatelessWidget {
  const GoalsApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Goals',
      theme: appTheme,
      home: const GoalsListScreen(),
    );
  }
}
