import 'package:material_ui/material_ui.dart';

import '../theme/app_theme.dart';

/// Round green "+" with a light ring and a shadow, like the add button in
/// the Kotlin dashboard's bottom bar.
class AddGoalFab extends StatelessWidget {
  const AddGoalFab({super.key, required this.onPressed});

  final VoidCallback onPressed;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      button: true,
      label: 'New goal',
      child: Container(
        width: AppDimens.fabSize,
        height: AppDimens.fabSize,
        padding: const EdgeInsets.all(4),
        decoration: const BoxDecoration(
          color: AppColors.background,
          shape: BoxShape.circle,
          boxShadow: [
            BoxShadow(
              color: Color(0x33000000),
              blurRadius: 16,
              offset: Offset(0, 4),
            ),
          ],
        ),
        child: Material(
          key: const ValueKey('new_goal_button'),
          color: AppColors.green700,
          shape: const CircleBorder(),
          clipBehavior: Clip.antiAlias,
          child: InkWell(
            onTap: onPressed,
            child: const Icon(Icons.add, color: Colors.white, size: 32),
          ),
        ),
      ),
    );
  }
}
