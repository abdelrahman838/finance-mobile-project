import 'package:flutter/foundation.dart';
import 'package:material_ui/material_ui.dart';
import 'package:supabase/supabase.dart';

import 'bridge/host_bridge.dart';
import 'data/fake_goal_repository.dart';
import 'data/goal_repository.dart';
import 'data/supabase_goal_repository.dart';
import 'ui/screens/goals_list_screen.dart';
import 'ui/theme/app_theme.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(GoalsApp(repository: await createRepository(const HostBridge())));
}

/// Uses Supabase inside the Kotlin app, and sample data when the module runs on
/// its own with `flutter run`.
Future<GoalRepository> createRepository(HostBridge bridge) async {
  final config = await bridge.getConfig();
  if (config == null) {
    if (kDebugMode) return FakeGoalRepository();
    throw StateError('The goals module must be opened from the Kotlin app.');
  }
  final client = SupabaseClient(
    config.url,
    config.anonKey,
    accessToken: () async => (await bridge.getSession()).accessToken,
  );
  return SupabaseGoalRepository(
    client,
    currentUserId: () async => (await bridge.getSession()).userId,
  );
}

class GoalsApp extends StatelessWidget {
  const GoalsApp({super.key, required this.repository});

  final GoalRepository repository;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Goals',
      debugShowCheckedModeBanner: false,
      theme: appTheme,
      home: GoalsListScreen(repository: repository),
    );
  }
}
