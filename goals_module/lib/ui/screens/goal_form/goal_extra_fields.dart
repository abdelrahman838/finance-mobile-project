import 'package:material_ui/material_ui.dart';

import '../../format.dart';
import '../../theme/app_theme.dart';
import '../../widgets/form_field_box.dart';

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
