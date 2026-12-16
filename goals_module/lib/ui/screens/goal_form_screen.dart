import 'package:material_ui/material_ui.dart';

import '../../data/goal.dart';
import '../../data/goal_repository.dart';
import '../format.dart';
import '../goal_style.dart';
import '../theme/app_theme.dart';
import '../widgets/amount_field.dart';
import '../widgets/app_buttons.dart';
import '../widgets/form_field_box.dart';
import '../widgets/goals_top_bar.dart';
import '../widgets/state_views.dart';
import 'goal_form/goal_extra_fields.dart';
import 'goal_form/goal_form_validation.dart';
import 'goal_form/goal_pickers.dart';
import 'goal_form/goal_preview_card.dart';

/// Creates a goal, or edits [goal] when given. Pops with the saved [Goal],
/// or null when cancelled.
class GoalFormScreen extends StatefulWidget {
  const GoalFormScreen({super.key, required this.repository, this.goal});

  final GoalRepository repository;

  /// The goal to edit; null to create a new one.
  final Goal? goal;

  @override
  State<GoalFormScreen> createState() => _GoalFormScreenState();
}

class _GoalFormScreenState extends State<GoalFormScreen> {
  final _title = TextEditingController();
  final _amount = TextEditingController();
  final _description = TextEditingController();

  String _icon = goalIcons.first.key;
  String _color = goalColorHexes.first;
  String? _category;
  DateTime? _deadline;

  /// Errors only show after the first save attempt, then update live.
  bool _submitted = false;
  bool _saving = false;

  bool get _isEditing => widget.goal != null;

  @override
  void initState() {
    super.initState();
    final goal = widget.goal;
    if (goal == null) return;
    _title.text = goal.title;
    _amount.text = amountText(goal.targetAmount);
    _description.text = goal.description;
    _icon = goalIconStyle(goal.icon).key;
    _color = goal.color ?? goalColorHexes.first;
    _category = goal.category;
    _deadline = goal.deadline;
  }

  @override
  void dispose() {
    _title.dispose();
    _amount.dispose();
    _description.dispose();
    super.dispose();
  }

  String? get _titleError => _submitted ? validateGoalTitle(_title.text) : null;

  String? get _amountError => _submitted ? validateAmount(_amount.text) : null;

  String? get _deadlineError => _submitted
      ? validateDeadline(_deadline, original: widget.goal?.deadline)
      : null;

  bool get _isValid =>
      validateGoalTitle(_title.text) == null &&
      validateAmount(_amount.text) == null &&
      validateDeadline(_deadline, original: widget.goal?.deadline) == null;

  Future<void> _save() async {
    FocusScope.of(context).unfocus();
    setState(() {
      _submitted = true;
    });
    if (!_isValid) return;

    final draft = GoalDraft(
      title: _title.text,
      targetAmount: parseAmount(_amount.text)!,
      description: _description.text,
      deadline: _deadline,
      icon: _icon,
      color: _color,
      category: _category,
    );

    setState(() {
      _saving = true;
    });
    try {
      final goal = widget.goal;
      final saved = goal == null
          ? await widget.repository.createGoal(draft)
          : await widget.repository.updateGoal(goal.id, draft);
      if (mounted) Navigator.pop(context, saved);
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _saving = false;
      });
      ScaffoldMessenger.of(context)
          .showSnackBar(SnackBar(content: Text(failureMessage(error))));
    }
  }

  String get _previewSubtitle {
    final parts = [
      _category ?? 'Savings goal',
      if (_deadline != null) 'Due ${formatShortDate(_deadline!)}',
    ];
    return parts.join(' · ');
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.symmetric(
            horizontal: AppDimens.screenPadding,
            vertical: 12,
          ),
          children: [
            GoalsTopBar(
              title: _isEditing ? 'Edit Goal' : 'New Goal',
              onBack: () => Navigator.maybePop(context),
            ),
            const SizedBox(height: AppDimens.fieldGap),
            GoalPreviewCard(
              title: _title.text,
              subtitle: _previewSubtitle,
              targetAmount: parseAmount(_amount.text),
              iconKey: _icon,
            ),
            const SizedBox(height: AppDimens.fieldGap),
            BorderedTextField(
              label: 'Goal title',
              controller: _title,
              icon: Icons.flag_outlined,
              hint: 'e.g. New laptop',
              maxLength: maxGoalTitleLength,
              errorText: _titleError,
              onChanged: (_) => setState(() {}),
              fieldKey: const ValueKey('goal_title_input'),
            ),
            const SizedBox(height: AppDimens.fieldGap),
            AmountField(
              label: 'Target amount',
              controller: _amount,
              errorText: _amountError,
              onChanged: (_) => setState(() {}),
              fieldKey: const ValueKey('goal_amount_input'),
            ),
            if (widget.goal case final goal?) ...[
              const SizedBox(height: AppDimens.labelGap),
              Padding(
                padding: const EdgeInsets.only(left: 4),
                child: Text(
                  'Saved so far: ${formatMoney(goal.currentAmount)}. '
                  'Use Add money or Withdraw to change it.',
                  style: AppText.rowSubtitle,
                ),
              ),
            ],
            const SizedBox(height: AppDimens.fieldGap),
            GoalIconPicker(
              selected: _icon,
              onSelected: (key) => setState(() {
                _icon = key;
              }),
            ),
            const SizedBox(height: AppDimens.fieldGap),
            GoalColorPicker(
              selected: _color,
              onSelected: (hex) => setState(() {
                _color = hex;
              }),
            ),
            const SizedBox(height: AppDimens.fieldGap),
            GoalCategoryPicker(
              selected: _category,
              onSelected: (category) => setState(() {
                _category = category;
              }),
            ),
            const SizedBox(height: AppDimens.fieldGap),
            GoalDeadlineField(
              deadline: _deadline,
              errorText: _deadlineError,
              onChanged: (date) => setState(() {
                _deadline = date;
              }),
            ),
            const SizedBox(height: AppDimens.fieldGap),
            BorderedTextField(
              label: 'Description (optional)',
              controller: _description,
              icon: Icons.edit_outlined,
              hint: 'What is it for?',
              showClear: true,
              textInputAction: TextInputAction.done,
            ),
            const SizedBox(height: AppDimens.fieldGap),
            PrimaryButton(
              key: const ValueKey('save_goal_button'),
              label: 'Save Goal',
              icon: Icons.check,
              isLoading: _saving,
              onPressed: _save,
            ),
            const SizedBox(height: 24),
          ],
        ),
      ),
    );
  }
}

/// `1200` or `12.5`: an amount as the user would type it.
String amountText(double amount) {
  final fixed = amount.toStringAsFixed(2);
  if (fixed.endsWith('.00')) return fixed.substring(0, fixed.length - 3);
  if (fixed.endsWith('0')) return fixed.substring(0, fixed.length - 1);
  return fixed;
}
