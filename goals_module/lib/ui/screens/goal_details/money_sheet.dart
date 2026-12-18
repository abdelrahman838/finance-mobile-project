import 'package:material_ui/material_ui.dart';

import '../../../data/goal.dart';
import '../../format.dart';
import '../../theme/app_theme.dart';
import '../../widgets/amount_field.dart';
import '../../widgets/app_buttons.dart';
import '../../widgets/state_views.dart';
import '../goal_form/goal_form_validation.dart';

enum MoneyAction { add, withdraw }

/// Shows the Add money / Withdraw sheet. Completes with the updated goal, or
/// null when the user closes it.
///
/// [available] is the most that can move: the main balance for
/// [MoneyAction.add] (null when unknown), the saved amount for
/// [MoneyAction.withdraw]. [submit] makes the repository call.
Future<Goal?> showMoneySheet(
  BuildContext context, {
  required MoneyAction action,
  required Goal goal,
  required double? available,
  required Future<Goal> Function(double amount) submit,
}) {
  return showModalBottomSheet<Goal>(
    context: context,
    isScrollControlled: true,
    builder: (_) => MoneySheet(
      action: action,
      goal: goal,
      available: available,
      submit: submit,
    ),
  );
}

class MoneySheet extends StatefulWidget {
  const MoneySheet({
    super.key,
    required this.action,
    required this.goal,
    required this.available,
    required this.submit,
  });

  final MoneyAction action;
  final Goal goal;
  final double? available;
  final Future<Goal> Function(double amount) submit;

  @override
  State<MoneySheet> createState() => _MoneySheetState();
}

class _MoneySheetState extends State<MoneySheet> {
  final _amount = TextEditingController();
  String? _error;
  bool _busy = false;

  bool get _isAdd => widget.action == MoneyAction.add;

  @override
  void dispose() {
    _amount.dispose();
    super.dispose();
  }

  /// The "Rest" / "All" chip value, or null when it makes no sense.
  double? get _fillAmount {
    if (_isAdd) {
      final rest = widget.goal.targetAmount - widget.goal.currentAmount;
      final available = widget.available;
      if (rest <= 0) return null;
      return available == null || rest <= available ? rest : null;
    }
    return widget.goal.currentAmount > 0 ? widget.goal.currentAmount : null;
  }

  String? _check(String text) {
    final error = validateAmount(text);
    if (error != null) return error;
    final available = widget.available;
    if (available != null && parseAmount(text)! > available + 1e-9) {
      return _isAdd
          ? 'You only have ${formatMoney(available)} available.'
          : 'Only ${formatMoney(available)} is saved in this goal.';
    }
    return null;
  }

  void _setAmount(double amount) {
    _amount.text = amountText(amount);
    setState(() {
      _error = null;
    });
  }

  Future<void> _submit() async {
    final error = _check(_amount.text);
    if (error != null) {
      setState(() {
        _error = error;
      });
      return;
    }
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      final updated = await widget.submit(parseAmount(_amount.text)!);
      if (mounted) Navigator.pop(context, updated);
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _busy = false;
        _error = failureMessage(error);
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    final available = widget.available;
    final amount = parseAmount(_amount.text);
    final fill = _fillAmount;
    return Padding(
      padding: EdgeInsets.fromLTRB(
        AppDimens.screenPadding,
        0,
        AppDimens.screenPadding,
        MediaQuery.viewInsetsOf(context).bottom + 24,
      ),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            _isAdd
                ? 'Add to ${widget.goal.title}'
                : 'Withdraw from ${widget.goal.title}',
            maxLines: 2,
            overflow: TextOverflow.ellipsis,
            style: AppText.screenTitle,
          ),
          const SizedBox(height: 4),
          Text(
            _isAdd
                ? 'Available balance: '
                      '${available == null ? '—' : formatMoney(available)}'
                : 'Saved in this goal: ${formatMoney(widget.goal.currentAmount)}',
            style: AppText.rowSubtitle,
          ),
          const SizedBox(height: AppDimens.fieldGap),
          AmountField(
            controller: _amount,
            autofocus: true,
            errorText: _error,
            onChanged: (_) => setState(() {
              _error = null;
            }),
            fieldKey: const ValueKey('money_amount_input'),
          ),
          const SizedBox(height: 12),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              for (final quick in const [10.0, 50.0, 100.0])
                _QuickChip(
                  label: formatMoney(quick, withCents: false),
                  onTap: () => _setAmount(quick),
                ),
              if (fill != null)
                _QuickChip(
                  label: _isAdd ? 'Rest ${formatMoney(fill)}' : 'All',
                  onTap: () => _setAmount(fill),
                ),
            ],
          ),
          const SizedBox(height: AppDimens.fieldGap),
          PrimaryButton(
            key: const ValueKey('confirm_money_button'),
            label: amount == null || amount <= 0
                ? (_isAdd ? 'Add money' : 'Withdraw')
                : '${_isAdd ? 'Add' : 'Withdraw'} ${formatMoney(amount)}',
            icon: _isAdd ? Icons.add : Icons.remove,
            isLoading: _busy,
            onPressed: amount == null || amount <= 0 ? null : _submit,
          ),
        ],
      ),
    );
  }
}

class _QuickChip extends StatelessWidget {
  const _QuickChip({required this.label, required this.onTap});

  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: AppColors.green100,
      borderRadius: BorderRadius.circular(100),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(100),
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
          child: Text(
            label,
            style: const TextStyle(
              color: AppColors.green700,
              fontSize: 14,
              fontWeight: FontWeight.w600,
            ),
          ),
        ),
      ),
    );
  }
}
