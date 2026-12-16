import 'package:material_ui/material_ui.dart';

import '../goal_style.dart';
import '../theme/app_theme.dart';

/// Rounded progress bar in the goal's own color. Full when the target is met
/// or exceeded.
class GoalProgressBar extends StatelessWidget {
  const GoalProgressBar({
    super.key,
    required this.progress,
    required this.color,
    this.height = 8,
    this.trackColor = AppColors.chipGray,
  });

  /// 0 to 1.
  final double progress;
  final Color color;
  final double height;
  final Color trackColor;

  @override
  Widget build(BuildContext context) {
    final value = progress.clamp(0.0, 1.0);
    return Semantics(
      label: 'Progress',
      value: '${(value * 100).round()}%',
      child: ClipRRect(
        borderRadius: BorderRadius.circular(AppDimens.barRadius),
        child: SizedBox(
          height: height,
          child: Stack(
            fit: StackFit.expand,
            children: [
              ColoredBox(color: trackColor),
              FractionallySizedBox(
                alignment: Alignment.centerLeft,
                widthFactor: value,
                child: DecoratedBox(
                  decoration: BoxDecoration(
                    color: color,
                    borderRadius: BorderRadius.circular(AppDimens.barRadius),
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Rounded square with the goal's icon, like the category tile in the
/// Kotlin transaction rows.
class GoalIconTile extends StatelessWidget {
  const GoalIconTile({
    super.key,
    required this.iconKey,
    this.size = AppDimens.iconTileSize,
  });

  final String? iconKey;
  final double size;

  @override
  Widget build(BuildContext context) {
    final style = goalIconStyle(iconKey);
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        color: style.background,
        borderRadius: BorderRadius.circular(AppDimens.iconTileRadius),
      ),
      child: Icon(style.icon, color: style.tint, size: size * 0.46),
    );
  }
}
