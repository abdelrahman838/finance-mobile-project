import 'package:material_ui/material_ui.dart';

import '../../format.dart';
import '../../goal_style.dart';
import '../../theme/app_theme.dart';

/// Dark card at the top of the form that shows the goal as it is typed,
/// like `TransactionSummaryCard` in the Kotlin app.
class GoalPreviewCard extends StatelessWidget {
  const GoalPreviewCard({
    super.key,
    required this.title,
    required this.subtitle,
    required this.targetAmount,
    required this.iconKey,
  });

  final String title;
  final String subtitle;
  final double? targetAmount;
  final String iconKey;

  @override
  Widget build(BuildContext context) {
    final style = goalIconStyle(iconKey);
    final amount = targetAmount;
    return Container(
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        color: AppColors.surfaceDark,
        borderRadius: BorderRadius.circular(AppDimens.cardRadius),
      ),
      child: Row(
        children: [
          Container(
            width: 56,
            height: 56,
            decoration: BoxDecoration(
              color: style.background,
              borderRadius: BorderRadius.circular(AppDimens.iconTileRadius),
            ),
            child: Icon(style.icon, color: style.tint, size: 26),
          ),
          const SizedBox(width: 16),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title.trim().isEmpty ? 'New goal' : title.trim(),
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                  style: AppText.summaryTitle,
                ),
                const SizedBox(height: 4),
                Text(
                  subtitle,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: AppText.rowSubtitle.copyWith(
                    fontWeight: FontWeight.w500,
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(width: 8),
          Text(
            amount == null ? r'$0' : formatMoney(amount),
            style: const TextStyle(
              color: AppColors.lime,
              fontSize: 22,
              fontWeight: FontWeight.bold,
            ),
          ),
        ],
      ),
    );
  }
}
