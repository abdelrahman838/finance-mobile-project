import 'package:material_ui/material_ui.dart';

import '../../../data/goal.dart';
import '../../../data/goal_transaction.dart';
import '../../format.dart';
import '../../theme/app_theme.dart';
import '../../widgets/state_views.dart';

/// Category, description and deadline in a white card.
class GoalInfoCard extends StatelessWidget {
  const GoalInfoCard({super.key, required this.goal});

  final Goal goal;

  @override
  Widget build(BuildContext context) {
    final deadline = goal.deadline;
    final rows = [
      ('Category', goal.category ?? '—'),
      ('Target', formatMoney(goal.targetAmount)),
      ('Deadline', deadline == null ? 'None' : formatShortDate(deadline)),
      if (goal.description.trim().isNotEmpty) ('Notes', goal.description),
    ];
    return OutlinedCard(
      child: Column(
        children: [
          for (final (index, (label, value)) in rows.indexed) ...[
            if (index > 0) const Divider(),
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 14),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  SizedBox(
                    width: 96,
                    child: Text(label, style: AppText.rowSubtitle),
                  ),
                  Expanded(
                    child: Text(
                      value,
                      textAlign: TextAlign.end,
                      style: AppText.body,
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

/// Money moved into and out of the goal, newest first.
class GoalHistoryCard extends StatelessWidget {
  const GoalHistoryCard({super.key, required this.transactions});

  /// Null while loading.
  final List<GoalTransaction>? transactions;

  @override
  Widget build(BuildContext context) {
    final transactions = this.transactions;
    return OutlinedCard(
      child: transactions == null
          ? const Padding(
              padding: EdgeInsets.symmetric(vertical: 24),
              child: Center(child: CircularProgressIndicator()),
            )
          : transactions.isEmpty
          ? const EmptyState(
              icon: Icons.history,
              title: 'No activity yet',
              message: 'Money you add or withdraw shows up here.',
            )
          : Column(
              children: [
                for (final (index, transaction) in transactions.indexed) ...[
                  if (index > 0) const Divider(),
                  GoalTransactionRow(transaction: transaction),
                ],
              ],
            ),
    );
  }
}

/// A contribution reads as money leaving the balance ("-$50.00", ink); a
/// withdrawal as money coming back ("+$50.00", green), like the Kotlin rows.
class GoalTransactionRow extends StatelessWidget {
  const GoalTransactionRow({super.key, required this.transaction});

  final GoalTransaction transaction;

  @override
  Widget build(BuildContext context) {
    final isIn = transaction.isContribution;
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 16),
      child: Row(
        children: [
          Container(
            width: AppDimens.iconTileSize,
            height: AppDimens.iconTileSize,
            decoration: BoxDecoration(
              color: isIn ? AppColors.green100 : AppColors.peach,
              borderRadius: BorderRadius.circular(AppDimens.iconTileRadius),
            ),
            child: Icon(
              isIn
                  ? Icons.savings_outlined
                  : Icons.account_balance_wallet_outlined,
              color: isIn ? AppColors.green700 : AppColors.orange,
              size: 24,
            ),
          ),
          const SizedBox(width: 16),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  isIn ? 'Added to goal' : 'Withdrawn',
                  style: AppText.rowTitle,
                ),
                const SizedBox(height: 2),
                Text(
                  '${formatRelativeDate(transaction.date)} · ${transaction.time}',
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: AppText.rowSubtitle,
                ),
              ],
            ),
          ),
          const SizedBox(width: 8),
          Text(
            '${isIn ? '-' : '+'}${formatMoney(transaction.amount)}',
            style: AppText.rowTitle.copyWith(
              color: isIn ? AppColors.ink : AppColors.green700,
            ),
          ),
        ],
      ),
    );
  }
}
