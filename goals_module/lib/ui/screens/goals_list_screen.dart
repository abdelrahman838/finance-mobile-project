import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../../data/goal.dart';
import '../../data/goal_repository.dart';
import '../theme/app_theme.dart';
import '../widgets/status_bar_icons.dart';
import '../widgets/add_goal_fab.dart';
import '../widgets/state_views.dart';
import 'goal_details_screen.dart';
import 'goal_form_screen.dart';
import 'goals_list/goal_row.dart';
import 'goals_list/goals_hero.dart';

/// The first screen of the module: every goal with its progress.
class GoalsListScreen extends StatefulWidget {
  const GoalsListScreen({super.key, required this.repository});

  final GoalRepository repository;

  @override
  State<GoalsListScreen> createState() => _GoalsListScreenState();
}

class _GoalsListScreenState extends State<GoalsListScreen> {
  late Future<_GoalsData> _data = _load();

  Future<_GoalsData> _load() async {
    final balance = widget.repository.getBalance().then<double?>(
      (value) => value,
      // The list is still useful without the balance.
      onError: (Object _) => null,
    );
    final goals = await widget.repository.getGoals();
    return _GoalsData(sortGoals(goals), await balance);
  }

  Future<void> _refresh() {
    final next = _load();
    setState(() {
      _data = next;
    });
    return next.then((_) {}, onError: (Object _) {});
  }

  void _close() => SystemNavigator.pop();

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      floatingActionButton: AddGoalFab(onPressed: _createGoal),
      floatingActionButtonLocation: FloatingActionButtonLocation.centerFloat,
      body: StatusBarIcons(
        light: true,
        child: FutureBuilder<_GoalsData>(
          future: _data,
          builder: (context, snapshot) {
            final data = snapshot.connectionState == ConnectionState.done
                ? snapshot.data
                : null;
            final error = snapshot.connectionState == ConnectionState.done
                ? snapshot.error
                : null;
            return RefreshIndicator(
              onRefresh: _refresh,
              color: AppColors.green700,
              child: ListView(
                key: const ValueKey('goals_list'),
                padding: EdgeInsets.only(
                  bottom: MediaQuery.paddingOf(context).bottom + 120,
                ),
                children: [
                  GoalsHero(
                    summary: data == null ? null : _summarize(data),
                    onBack: _close,
                  ),
                  Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: AppDimens.screenPadding,
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const SizedBox(height: 28),
                        const Text('Your goals', style: AppText.sectionTitle),
                        const SizedBox(height: 16),
                        if (error != null)
                          ErrorBanner(error: error, onRetry: _refresh)
                        else if (data == null)
                          const _GoalsSkeleton()
                        else
                          GoalsCard(goals: data.goals, onGoalTap: _openGoal),
                      ],
                    ),
                  ),
                ],
              ),
            );
          },
        ),
      ),
    );
  }

  Future<void> _openGoal(Goal goal) async {
    await Navigator.push<void>(
      context,
      MaterialPageRoute(
        builder: (_) =>
            GoalDetailsScreen(repository: widget.repository, goal: goal),
      ),
    );
    if (mounted) await _refresh();
  }

  Future<void> _createGoal() async {
    final created = await Navigator.push<Goal>(
      context,
      MaterialPageRoute(
        builder: (_) => GoalFormScreen(repository: widget.repository),
      ),
    );
    if (created == null || !mounted) return;
    _showMessage('Goal created');
    await _refresh();
  }

  void _showMessage(String message) {
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(SnackBar(content: Text(message)));
  }

  static GoalsSummary _summarize(_GoalsData data) {
    final goals = data.goals;
    return GoalsSummary(
      totalSaved: goals.fold(0, (sum, goal) => sum + goal.currentAmount),
      totalTarget: goals.fold(0, (sum, goal) => sum + goal.targetAmount),
      completed: goals.where((goal) => goal.isTargetReached).length,
      count: goals.length,
      balance: data.balance,
    );
  }
}

/// Unfinished goals first, soonest deadline first (no deadline last), then
/// finished goals. Keeps the repository's order otherwise.
List<Goal> sortGoals(List<Goal> goals) {
  final indexed = goals.indexed.toList();
  indexed.sort((a, b) {
    final (indexA, goalA) = a;
    final (indexB, goalB) = b;
    if (goalA.isTargetReached != goalB.isTargetReached) {
      return goalA.isTargetReached ? 1 : -1;
    }
    final deadlineA = goalA.deadline;
    final deadlineB = goalB.deadline;
    if (deadlineA != null && deadlineB != null) {
      final byDate = deadlineA.compareTo(deadlineB);
      if (byDate != 0) return byDate;
    } else if (deadlineA != null || deadlineB != null) {
      return deadlineA != null ? -1 : 1;
    }
    return indexA.compareTo(indexB);
  });
  return [for (final (_, goal) in indexed) goal];
}

class _GoalsData {
  const _GoalsData(this.goals, this.balance);

  final List<Goal> goals;
  final double? balance;
}

class _GoalsSkeleton extends StatelessWidget {
  const _GoalsSkeleton();

  @override
  Widget build(BuildContext context) {
    return OutlinedCard(
      child: Column(
        children: [
          for (var i = 0; i < 3; i++) ...[
            if (i > 0) const Divider(),
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 16),
              child: Row(
                children: [
                  SkeletonBox(width: 52, height: 52, radius: 16),
                  SizedBox(width: 16),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        SkeletonBox(width: 140, height: 16),
                        SizedBox(height: 8),
                        SkeletonBox(width: 180, height: 12),
                        SizedBox(height: 10),
                        SkeletonBox(width: double.infinity, height: 8),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ],
        ],
      ),
    );
  }
}
