import 'package:material_ui/material_ui.dart';

import '../../data/goal.dart';
import '../../data/goal_failure.dart';
import '../../data/goal_repository.dart';

/// Minimal starting point showing how a screen uses [GoalRepository].
class GoalsListScreen extends StatefulWidget {
  const GoalsListScreen({super.key, required this.repository});

  final GoalRepository repository;

  @override
  State<GoalsListScreen> createState() => _GoalsListScreenState();
}

class _GoalsListScreenState extends State<GoalsListScreen> {
  late final Future<List<Goal>> _goals = widget.repository.getGoals();

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Goals')),
      body: FutureBuilder<List<Goal>>(
        future: _goals,
        builder: (context, snapshot) {
          final error = snapshot.error;
          if (error != null) {
            final failure = error is GoalFailure
                ? error
                : const GoalFailure(GoalFailureType.unknown);
            return Center(child: Text(failure.message));
          }
          final goals = snapshot.data;
          if (goals == null) {
            return const Center(child: CircularProgressIndicator());
          }
          return ListView.builder(
            itemCount: goals.length,
            itemBuilder: (context, index) {
              final goal = goals[index];
              return ListTile(
                title: Text(goal.title),
                subtitle: LinearProgressIndicator(value: goal.progress),
              );
            },
          );
        },
      ),
    );
  }
}
