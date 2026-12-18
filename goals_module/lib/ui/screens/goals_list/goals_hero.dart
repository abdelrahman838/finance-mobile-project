import 'package:material_ui/material_ui.dart';

import '../../format.dart';
import '../../theme/app_theme.dart';
import '../../widgets/goals_top_bar.dart';
import '../../widgets/state_views.dart';

/// Totals shown in the dark header of the goals list.
class GoalsSummary {
  const GoalsSummary({
    required this.totalSaved,
    required this.totalTarget,
    required this.completed,
    required this.count,
    required this.balance,
  });

  final double totalSaved;
  final double totalTarget;
  final int completed;
  final int count;

  /// Null while it loads or when it failed.
  final double? balance;
}

/// Dark header with rounded bottom corners, like `DashboardHeader`.
class GoalsHero extends StatelessWidget {
  const GoalsHero({super.key, required this.summary, required this.onBack});

  /// Null while loading.
  final GoalsSummary? summary;
  final VoidCallback onBack;

  @override
  Widget build(BuildContext context) {
    final summary = this.summary;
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
        24,
      ),
      child: Column(
        children: [
          GoalsTopBar(title: 'Goals', onBack: onBack, dark: true),
          const SizedBox(height: 28),
          const Text('TOTAL SAVED', style: AppText.overlineOnDark),
          const SizedBox(height: 6),
          if (summary == null)
            const SkeletonBox(
              width: 200,
              height: 52,
              color: AppColors.barDark,
              radius: 12,
            )
          else
            _HeroAmount(amount: summary.totalSaved),
          const SizedBox(height: 12),
          _Pill(
            text: summary == null
                ? 'Loading goals…'
                : summary.count == 0
                ? 'No goals yet'
                : '${summary.completed} of ${summary.count} goals completed',
          ),
          const SizedBox(height: 28),
          Row(
            children: [
              Expanded(
                child: _SummaryTile(
                  label: 'Available',
                  amount: summary?.balance,
                  icon: Icons.account_balance_wallet_outlined,
                  iconBackground: AppColors.lime,
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: _SummaryTile(
                  label: 'Target total',
                  amount: summary?.totalTarget,
                  icon: Icons.flag_outlined,
                  iconBackground: Colors.white,
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _HeroAmount extends StatelessWidget {
  const _HeroAmount({required this.amount});

  final double amount;

  @override
  Widget build(BuildContext context) {
    final parts = splitMoney(amount);
    return FittedBox(
      fit: BoxFit.scaleDown,
      child: Text.rich(
        TextSpan(
          children: [
            TextSpan(text: parts.whole, style: AppText.heroAmount),
            TextSpan(text: parts.cents, style: AppText.heroCents),
          ],
        ),
      ),
    );
  }
}

class _Pill extends StatelessWidget {
  const _Pill({required this.text});

  final String text;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      decoration: BoxDecoration(
        color: AppColors.cardDark,
        borderRadius: BorderRadius.circular(100),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          const Icon(
            Icons.emoji_events_outlined,
            color: AppColors.lime,
            size: 18,
          ),
          const SizedBox(width: 8),
          Flexible(
            child: Text(
              text,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: const TextStyle(
                color: AppColors.lime,
                fontSize: 14,
                fontWeight: FontWeight.w600,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

/// Like `SummaryCard` in the Kotlin dashboard.
class _SummaryTile extends StatelessWidget {
  const _SummaryTile({
    required this.label,
    required this.amount,
    required this.icon,
    required this.iconBackground,
  });

  final String label;
  final double? amount;
  final IconData icon;
  final Color iconBackground;

  @override
  Widget build(BuildContext context) {
    final amount = this.amount;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 18),
      decoration: BoxDecoration(
        color: AppColors.cardDark,
        borderRadius: BorderRadius.circular(AppDimens.smallCardRadius),
      ),
      child: Row(
        children: [
          Container(
            width: 44,
            height: 44,
            decoration: BoxDecoration(
              color: iconBackground,
              shape: BoxShape.circle,
            ),
            child: Icon(icon, color: AppColors.ink, size: 20),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(label, style: AppText.labelOnDark),
                Text(
                  amount == null ? '—' : formatMoney(amount),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: AppText.cardAmountOnDark,
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
