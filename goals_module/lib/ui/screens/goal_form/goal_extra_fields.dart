import 'package:material_ui/material_ui.dart';

import '../../format.dart';
import '../../goal_style.dart';
import '../../theme/app_theme.dart';
import '../../widgets/form_field_box.dart';

/// Category chips on a grey track, styled like the Kotlin Expense/Income
/// toggle: the selected chip is white with a green dot.
class GoalCategoryPicker extends StatelessWidget {
  const GoalCategoryPicker({
    super.key,
    required this.selected,
    required this.onSelected,
  });

  /// Null when nothing is picked.
  final String? selected;

  /// Called with null when the selected chip is tapped again.
  final ValueChanged<String?> onSelected;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const FieldLabel('Category'),
        const SizedBox(height: AppDimens.labelGap),
        Container(
          width: double.infinity,
          padding: const EdgeInsets.all(4),
          decoration: BoxDecoration(
            color: AppColors.chipGray,
            borderRadius: BorderRadius.circular(AppDimens.fieldRadius),
          ),
          child: Wrap(
            spacing: 4,
            runSpacing: 4,
            children: [
              for (final category in goalCategories)
                _CategoryChip(
                  label: category,
                  isSelected: category == selected,
                  onTap: () =>
                      onSelected(category == selected ? null : category),
                ),
            ],
          ),
        ),
      ],
    );
  }
}

class _CategoryChip extends StatelessWidget {
  const _CategoryChip({
    required this.label,
    required this.isSelected,
    required this.onTap,
  });

  final String label;
  final bool isSelected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Semantics(
      button: true,
      selected: isSelected,
      child: Material(
        key: ValueKey('goal_category_$label'),
        color: isSelected ? AppColors.surface : Colors.transparent,
        elevation: isSelected ? 1 : 0,
        borderRadius: BorderRadius.circular(AppDimens.toggleInnerRadius),
        child: InkWell(
          onTap: onTap,
          borderRadius: BorderRadius.circular(AppDimens.toggleInnerRadius),
          child: Padding(
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                if (isSelected) ...[
                  Container(
                    width: 6,
                    height: 6,
                    decoration: const BoxDecoration(
                      color: AppColors.green700,
                      shape: BoxShape.circle,
                    ),
                  ),
                  const SizedBox(width: 8),
                ],
                Text(
                  label,
                  style: TextStyle(
                    color: isSelected ? AppColors.ink : AppColors.inkMuted,
                    fontSize: 15,
                    fontWeight: isSelected ? FontWeight.w600 : FontWeight.w500,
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

/// Optional deadline, like `DateTimeField` in the Kotlin app: tap to pick a
/// date, "×" to clear it.
class GoalDeadlineField extends StatelessWidget {
  const GoalDeadlineField({
    super.key,
    required this.deadline,
    required this.onChanged,
    this.errorText,
  });

  final DateTime? deadline;
  final ValueChanged<DateTime?> onChanged;
  final String? errorText;

  Future<void> _pick(BuildContext context) async {
    final now = DateTime.now();
    final today = DateTime(now.year, now.month, now.day);
    final current = deadline;
    final picked = await showDatePicker(
      context: context,
      initialDate: current != null && !current.isBefore(today)
          ? current
          : today.add(const Duration(days: 30)),
      firstDate: today,
      lastDate: DateTime(today.year + 50),
      helpText: 'Goal deadline',
    );
    if (picked != null) onChanged(picked);
  }

  @override
  Widget build(BuildContext context) {
    final deadline = this.deadline;
    return GestureDetector(
      key: const ValueKey('goal_deadline_field'),
      behavior: HitTestBehavior.opaque,
      onTap: () => _pick(context),
      child: FormFieldBox(
        label: 'Deadline (optional)',
        errorText: errorText,
        child: Row(
          children: [
            const Icon(
              Icons.calendar_today_outlined,
              size: 20,
              color: AppColors.inkMuted,
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                deadline == null
                    ? 'No deadline'
                    : '${formatShortDate(deadline)} · ${deadlineStatus(deadline)}',
                style: AppText.fieldInput.copyWith(
                  fontSize: 15,
                  color: deadline == null ? AppColors.inkHint : AppColors.ink,
                ),
              ),
            ),
            if (deadline != null)
              IconButton(
                tooltip: 'Remove deadline',
                visualDensity: VisualDensity.compact,
                icon: const Icon(
                  Icons.close,
                  size: 20,
                  color: AppColors.inkMuted,
                ),
                onPressed: () => onChanged(null),
              )
            else
              const Icon(Icons.keyboard_arrow_down, color: AppColors.inkMuted),
          ],
        ),
      ),
    );
  }
}
