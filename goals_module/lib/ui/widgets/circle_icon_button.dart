import 'package:material_ui/material_ui.dart';

import '../theme/app_theme.dart';

/// The 44dp round button the Kotlin app uses for "back".
///
/// The light version is white with an outline; the dark version sits on the
/// dark header.
class CircleIconButton extends StatelessWidget {
  const CircleIconButton({
    super.key,
    required this.icon,
    required this.tooltip,
    required this.onPressed,
    this.dark = false,
  });

  final IconData icon;
  final String tooltip;
  final VoidCallback? onPressed;
  final bool dark;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      button: true,
      label: tooltip,
      child: Material(
        color: dark ? AppColors.cardDark : AppColors.surface,
        shape: CircleBorder(
          side: dark
              ? BorderSide.none
              : const BorderSide(color: AppColors.outline),
        ),
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: onPressed,
          child: SizedBox.square(
            dimension: AppDimens.circleButtonSize,
            child: Icon(
              icon,
              size: 22,
              color: dark ? Colors.white : AppColors.ink,
            ),
          ),
        ),
      ),
    );
  }
}
