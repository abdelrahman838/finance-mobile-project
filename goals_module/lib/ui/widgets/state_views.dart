import 'package:material_ui/material_ui.dart';

import '../../data/goal_failure.dart';
import '../theme/app_theme.dart';

/// White rounded card with a 1dp outline, like the Kotlin
/// "Recent transactions" container.
class OutlinedCard extends StatelessWidget {
  const OutlinedCard({
    super.key,
    required this.child,
    this.padding = const EdgeInsets.symmetric(horizontal: 20, vertical: 6),
  });

  final Widget child;
  final EdgeInsetsGeometry padding;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: padding,
      decoration: BoxDecoration(
        color: AppColors.surface,
        borderRadius: BorderRadius.circular(AppDimens.cardRadius),
        border: Border.all(color: AppColors.outline),
      ),
      child: child,
    );
  }
}

/// Icon, title and hint, shown inside a card when a list is empty.
class EmptyState extends StatelessWidget {
  const EmptyState({
    super.key,
    required this.icon,
    required this.title,
    required this.message,
  });

  final IconData icon;
  final String title;
  final String message;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 28),
      child: Column(
        children: [
          Container(
            width: 64,
            height: 64,
            decoration: const BoxDecoration(
              color: AppColors.green100,
              shape: BoxShape.circle,
            ),
            child: Icon(icon, color: AppColors.green700, size: 30),
          ),
          const SizedBox(height: 16),
          Text(title, style: AppText.rowTitle),
          const SizedBox(height: 4),
          Text(
            message,
            textAlign: TextAlign.center,
            style: AppText.rowSubtitle.copyWith(fontSize: 14),
          ),
        ],
      ),
    );
  }
}

/// Soft red banner with the failure message and a retry button.
class ErrorBanner extends StatelessWidget {
  const ErrorBanner({super.key, required this.error, this.onRetry});

  /// Usually a [GoalFailure]; anything else shows a generic message.
  final Object error;
  final VoidCallback? onRetry;

  @override
  Widget build(BuildContext context) {
    final onRetry = this.onRetry;
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.fromLTRB(16, 12, 8, 12),
      decoration: BoxDecoration(
        color: AppColors.expenseRedSoft,
        borderRadius: BorderRadius.circular(AppDimens.iconTileRadius),
      ),
      child: Row(
        children: [
          const Icon(Icons.error_outline, color: AppColors.expenseRed),
          const SizedBox(width: 12),
          Expanded(
            child: Text(
              failureMessage(error),
              style: AppText.body.copyWith(color: AppColors.expenseRed),
            ),
          ),
          if (onRetry != null)
            TextButton(
              onPressed: onRetry,
              style: TextButton.styleFrom(
                foregroundColor: AppColors.expenseRed,
                textStyle: AppText.button.copyWith(fontSize: 14),
              ),
              child: const Text('Retry'),
            ),
        ],
      ),
    );
  }
}

/// The message to show for any error a repository call throws.
String failureMessage(Object error) => error is GoalFailure
    ? error.message
    : const GoalFailure(GoalFailureType.unknown).message;

/// A grey rounded block that stands in for content while it loads.
class SkeletonBox extends StatelessWidget {
  const SkeletonBox({
    super.key,
    required this.width,
    required this.height,
    this.color = AppColors.chipGray,
    this.radius = 8,
  });

  final double width;
  final double height;
  final Color color;
  final double radius;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: width,
      height: height,
      decoration: BoxDecoration(
        color: color,
        borderRadius: BorderRadius.circular(radius),
      ),
    );
  }
}
