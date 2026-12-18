import 'package:material_ui/material_ui.dart';

import '../../../data/goal.dart';
import '../../format.dart';
import '../../goal_style.dart';
import '../../theme/app_theme.dart';
import '../../widgets/goal_visuals.dart';
import '../../widgets/state_views.dart';

/// One goal: icon tile, title, "$450 of $1,200 · Due Jun 1", percent and a
/// progress bar.
class GoalRow extends StatelessWidget {
  const GoalRow({super.key, required this.goal, required this.onTap});

  final Goal goal;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      key: ValueKey('goal_row_${goal.id}'),
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 16),
        child: Row(
          children: [
            GoalIconTile(iconKey: goal.icon),
            const SizedBox(width: 16),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Expanded(
                        child: Text(
                          goal.title,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: AppText.rowTitle,
                        ),
                      ),
                      const SizedBox(width: 8),
                      Text(
                        formatPercent(goal.currentAmount, goal.targetAmount),
                        style: AppText.rowTitle.copyWith(
                          color: goal.isTargetReached
                              ? AppColors.green700
                              : AppColors.ink,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 2),
                  Text(
                    _subtitle(goal),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: AppText.rowSubtitle.copyWith(
                      color: !goal.isTargetReached && isOverdue(goal.deadline)
                          ? AppColors.expenseRed
                          : AppColors.inkMuted,
                    ),
                  ),
                  const SizedBox(height: 10),
                  GoalProgressBar(
                    progress: goal.progress,
                    color: goalColor(goal.color),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  static String _subtitle(Goal goal) {
    final amounts =
        '${formatMoney(goal.currentAmount)} of ${formatMoney(goal.targetAmount)}';
    if (goal.isTargetExceeded) {
      return '$amounts · exceeded by ${formatMoney(goal.excessAmount)}';
    }
    if (goal.isTargetReached) return '$amounts · Completed';
    final deadline = goal.deadline;
    if (deadline == null) return amounts;
    if (isOverdue(deadline)) return '$amounts · ${deadlineStatus(deadline)}';
    return '$amounts · Due ${formatShortDate(deadline)}';
  }
}

/// White card holding the goal rows, separated by dividers.
class GoalsCard extends StatelessWidget {
  const GoalsCard({super.key, required this.goals, required this.onGoalTap});

  final List<Goal> goals;
  final ValueChanged<Goal> onGoalTap;

  @override
  Widget build(BuildContext context) {
    return OutlinedCard(
      child: goals.isEmpty
          ? const EmptyState(
              icon: Icons.savings_outlined,
              title: 'No goals yet',
              message: 'Tap + to start saving for something.',
            )
          : Column(
              children: [
                for (final (index, goal) in goals.indexed) ...[
                  if (index > 0) const Divider(),
                  GoalRow(goal: goal, onTap: () => onGoalTap(goal)),
                ],
              ],
            ),
    );
  }
}
