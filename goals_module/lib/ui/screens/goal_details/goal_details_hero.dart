import 'package:material_ui/material_ui.dart';

import '../../../data/goal.dart';
import '../../format.dart';
import '../../goal_style.dart';
import '../../theme/app_theme.dart';
import '../../widgets/circle_icon_button.dart';
import '../../widgets/goals_top_bar.dart';

enum GoalMenuAction { edit, delete }

/// Dark header of the details screen: progress ring, amounts and deadline.
class GoalDetailsHero extends StatelessWidget {
  const GoalDetailsHero({
    super.key,
    required this.goal,
    required this.onBack,
    required this.onMenu,
  });

  final Goal goal;
  final VoidCallback onBack;
  final ValueChanged<GoalMenuAction> onMenu;

  @override
  Widget build(BuildContext context) {
    final parts = splitMoney(goal.currentAmount);
    final overdue = !goal.isTargetReached && isOverdue(goal.deadline);
    return Container(
      width: double.infinity,
      decoration: const BoxDecoration(
        color: AppColors.surfaceDark,
        borderRadius: BorderRadius.vertical(
          bottom: Radius.circular(AppDimens.heroRadius),
        ),
      ),
      padding: EdgeInsets.fromLTRB(
        AppDimens.screenPadding,
        MediaQuery.paddingOf(context).top + 16,
        AppDimens.screenPadding,
        28,
      ),
      child: Column(
        children: [
          GoalsTopBar(
            title: goal.title,
            onBack: onBack,
            dark: true,
            trailing: _Menu(onSelected: onMenu),
          ),
          const SizedBox(height: 28),
          _ProgressRing(goal: goal),
          const SizedBox(height: 20),
          FittedBox(
            fit: BoxFit.scaleDown,
            child: Text.rich(
              TextSpan(
                children: [
                  TextSpan(
                    text: parts.whole,
                    style: AppText.heroAmount.copyWith(fontSize: 38),
                  ),
                  TextSpan(
                    text: parts.cents,
                    style: AppText.heroCents.copyWith(fontSize: 22),
                  ),
                  TextSpan(
                    text: '  of ${formatMoney(goal.targetAmount)}',
                    style: const TextStyle(
                      color: AppColors.onDarkMuted,
                      fontSize: 18,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 14),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
            decoration: BoxDecoration(
              color: AppColors.cardDark,
              borderRadius: BorderRadius.circular(100),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Icon(
                  goal.isTargetReached
                      ? Icons.emoji_events_outlined
                      : Icons.schedule,
                  size: 18,
                  color: overdue ? AppColors.expenseRed : AppColors.lime,
                ),
                const SizedBox(width: 8),
                Flexible(
                  child: Text(
                    _status(goal),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(
                      color: overdue ? AppColors.expenseRed : AppColors.lime,
                      fontSize: 14,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  static String _status(Goal goal) {
    if (goal.isTargetExceeded) {
      return 'Exceeded by ${formatMoney(goal.excessAmount)}';
    }
    if (goal.isTargetReached) return 'Goal reached!';
    final left = formatMoney(goal.targetAmount - goal.currentAmount);
    return '$left to go · ${deadlineStatus(goal.deadline)}';
  }
}

class _ProgressRing extends StatelessWidget {
  const _ProgressRing({required this.goal});

  final Goal goal;

  @override
  Widget build(BuildContext context) {
    final style = goalIconStyle(goal.icon);
    return SizedBox.square(
      dimension: 168,
      child: Stack(
        alignment: Alignment.center,
        children: [
          SizedBox.expand(
            child: CircularProgressIndicator(
              value: goal.progress,
              strokeWidth: 12,
              strokeCap: StrokeCap.round,
              color: AppColors.lime,
              backgroundColor: AppColors.barDark,
            ),
          ),
          Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(style.icon, color: AppColors.onDarkMuted, size: 22),
              const SizedBox(height: 4),
              Text(
                formatPercent(goal.currentAmount, goal.targetAmount),
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 34,
                  fontWeight: FontWeight.bold,
                  letterSpacing: -1,
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _Menu extends StatelessWidget {
  const _Menu({required this.onSelected});

  final ValueChanged<GoalMenuAction> onSelected;

  @override
  Widget build(BuildContext context) {
    return PopupMenuButton<GoalMenuAction>(
      key: const ValueKey('goal_menu'),
      tooltip: 'More',
      onSelected: onSelected,
      color: AppColors.surface,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(AppDimens.iconTileRadius),
      ),
      itemBuilder: (_) => const [
        PopupMenuItem(
          value: GoalMenuAction.edit,
          child: _MenuRow(icon: Icons.edit_outlined, label: 'Edit goal'),
        ),
        PopupMenuItem(
          value: GoalMenuAction.delete,
          child: _MenuRow(
            icon: Icons.delete_outline,
            label: 'Delete goal',
            color: AppColors.expenseRed,
          ),
        ),
      ],
      child: const IgnorePointer(
        child: CircleIconButton(
          icon: Icons.more_vert,
          tooltip: 'More',
          onPressed: null,
          dark: true,
        ),
      ),
    );
  }
}

class _MenuRow extends StatelessWidget {
  const _MenuRow({
    required this.icon,
    required this.label,
    this.color = AppColors.ink,
  });

  final IconData icon;
  final String label;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Icon(icon, color: color, size: 20),
        const SizedBox(width: 12),
        Text(label, style: AppText.body.copyWith(color: color)),
      ],
    );
  }
}
