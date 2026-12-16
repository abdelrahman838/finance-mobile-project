import 'package:material_ui/material_ui.dart';

import '../theme/app_theme.dart';
import 'circle_icon_button.dart';

/// Back button, centered title and an optional action, like
/// `AddTransactionTopBar` in the Kotlin app.
class GoalsTopBar extends StatelessWidget {
  const GoalsTopBar({
    super.key,
    required this.title,
    required this.onBack,
    this.trailing,
    this.dark = false,
  });

  final String title;
  final VoidCallback onBack;

  /// Shown on the right. Defaults to an empty 44dp box to keep the title
  /// centered.
  final Widget? trailing;
  final bool dark;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        CircleIconButton(
          icon: Icons.keyboard_arrow_left,
          tooltip: 'Back',
          onPressed: onBack,
          dark: dark,
        ),
        Expanded(
          child: Text(
            title,
            textAlign: TextAlign.center,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
            style: dark ? AppText.screenTitleOnDark : AppText.screenTitle,
          ),
        ),
        trailing ??
            const SizedBox.square(dimension: AppDimens.circleButtonSize),
      ],
    );
  }
}
