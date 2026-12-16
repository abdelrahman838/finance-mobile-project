import 'package:material_ui/material_ui.dart';

import '../../goal_style.dart';
import '../../theme/app_theme.dart';
import '../../widgets/form_field_box.dart';

/// Horizontal row of category cards, like `CategorySelectorRow` in the
/// Kotlin Add Transaction screen. Each category carries its own icon.
class GoalCategoryPicker extends StatelessWidget {
  const GoalCategoryPicker({
    super.key,
    required this.selected,
    required this.onSelected,
  });

  /// Null when the goal's stored category matches no card.
  final GoalCategory? selected;
  final ValueChanged<GoalCategory> onSelected;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const Padding(
          padding: EdgeInsets.only(left: 4),
          child: Text('CATEGORY', style: AppText.categoryLabel),
        ),
        const SizedBox(height: AppDimens.labelGap),
        SingleChildScrollView(
          scrollDirection: Axis.horizontal,
          clipBehavior: Clip.none,
          child: Row(
            children: [
              for (final (index, category) in goalCategories.indexed) ...[
                if (index > 0) const SizedBox(width: 12),
                _CategoryCard(
                  category: category,
                  isSelected: category == selected,
                  onTap: () => onSelected(category),
                ),
              ],
            ],
          ),
        ),
      ],
    );
  }
}

/// Like `CategoryCard`: dark when selected, white with an outline otherwise.
class _CategoryCard extends StatelessWidget {
  const _CategoryCard({
    required this.category,
    required this.isSelected,
    required this.onTap,
  });

  final GoalCategory category;
  final bool isSelected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final style = goalIconStyle(category.iconKey);
    return Semantics(
      button: true,
      selected: isSelected,
      label: '${category.label} category',
      child: Material(
        key: ValueKey('goal_category_${category.label}'),
        color: isSelected ? AppColors.ink : AppColors.surface,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(AppDimens.iconTileRadius),
          side: isSelected
              ? BorderSide.none
              : const BorderSide(color: AppColors.outline),
        ),
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: onTap,
          child: SizedBox(
            width: AppDimens.pickerCardWidth,
            height: AppDimens.pickerCardHeight,
            child: Column(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                Container(
                  width: 48,
                  height: 48,
                  decoration: BoxDecoration(
                    color: isSelected
                        ? AppColors.selectedIconBackground
                        : AppColors.background,
                    shape: BoxShape.circle,
                  ),
                  child: Icon(
                    style.icon,
                    size: 24,
                    color: isSelected ? AppColors.lime : AppColors.ink,
                  ),
                ),
                const SizedBox(height: 8),
                Text(
                  category.label,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                    color: isSelected ? AppColors.surface : AppColors.ink,
                    fontSize: 13,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

/// Row of round color swatches; the selected one gets a ring and a check.
class GoalColorPicker extends StatelessWidget {
  const GoalColorPicker({
    super.key,
    required this.selected,
    required this.onSelected,
  });

  /// Hex string, e.g. `#166B4F`.
  final String selected;
  final ValueChanged<String> onSelected;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const FieldLabel('Color'),
        const SizedBox(height: AppDimens.labelGap),
        Wrap(
          spacing: 14,
          runSpacing: 10,
          children: [
            for (final hex in goalColorHexes)
              _Swatch(
                hex: hex,
                isSelected: hex.toUpperCase() == selected.toUpperCase(),
                onTap: () => onSelected(hex),
              ),
          ],
        ),
      ],
    );
  }
}

class _Swatch extends StatelessWidget {
  const _Swatch({
    required this.hex,
    required this.isSelected,
    required this.onTap,
  });

  final String hex;
  final bool isSelected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      button: true,
      selected: isSelected,
      label: 'Color $hex',
      child: GestureDetector(
        key: ValueKey('goal_color_$hex'),
        onTap: onTap,
        child: Container(
          width: 44,
          height: 44,
          padding: const EdgeInsets.all(4),
          decoration: BoxDecoration(
            shape: BoxShape.circle,
            border: Border.all(
              color: isSelected ? AppColors.ink : Colors.transparent,
              width: 2,
            ),
          ),
          child: DecoratedBox(
            decoration: BoxDecoration(
              color: goalColor(hex),
              shape: BoxShape.circle,
            ),
            child: isSelected
                ? const Icon(Icons.check, color: Colors.white, size: 18)
                : null,
          ),
        ),
      ),
    );
  }
}
