import 'package:material_ui/material_ui.dart';

import '../../data/goal.dart';
import '../../data/goal_repository.dart';
import '../../data/goal_transaction.dart';
import '../format.dart';
import '../theme/app_theme.dart';
import '../widgets/status_bar_icons.dart';
import '../widgets/app_buttons.dart';
import '../widgets/state_views.dart';
import 'goal_details/goal_details_hero.dart';
import 'goal_details/goal_details_sections.dart';
import 'goal_details/money_sheet.dart';
import 'goal_form_screen.dart';

/// One goal: progress, money actions, details and history.
///
/// The list reloads when this screen closes, so it never needs a result.
class GoalDetailsScreen extends StatefulWidget {
  const GoalDetailsScreen({
    super.key,
    required this.repository,
    required this.goal,
  });

  final GoalRepository repository;
  final Goal goal;

  @override
  State<GoalDetailsScreen> createState() => _GoalDetailsScreenState();
}

class _GoalDetailsScreenState extends State<GoalDetailsScreen> {
  late Goal _goal = widget.goal;
  List<GoalTransaction>? _history;
  Object? _historyError;
  double? _balance;

  @override
  void initState() {
    super.initState();
    _loadExtras();
  }

  /// History and balance; the goal itself is already known.
  Future<void> _loadExtras() async {
    final balance = widget.repository.getBalance().then<double?>(
      (value) => value,
      onError: (Object _) => null,
    );
    try {
      final history = await widget.repository.history(_goal.id);
      if (!mounted) return;
      setState(() {
        _history = history;
        _historyError = null;
      });
    } catch (error) {
      if (!mounted) return;
      setState(() {
        _historyError = error;
      });
    }
    final value = await balance;
    if (!mounted) return;
    setState(() {
      _balance = value;
    });
  }

  Future<void> _moveMoney(MoneyAction action) async {
    final before = _goal;
    final updated = await showMoneySheet(
      context,
      action: action,
      goal: _goal,
      available: action == MoneyAction.add ? _balance : _goal.currentAmount,
      submit: (amount) => action == MoneyAction.add
          ? widget.repository.contribute(_goal.id, amount)
          : widget.repository.withdraw(_goal.id, amount),
    );
    if (updated == null || !mounted) return;

    setState(() {
      _goal = updated;
    });
    final moved = (updated.currentAmount - before.currentAmount).abs();
    final reached = !before.isTargetReached && updated.isTargetReached;
    _showMessage(
      reached
          ? 'Goal reached! You saved ${formatMoney(updated.currentAmount)}.'
          : action == MoneyAction.add
          ? 'Added ${formatMoney(moved)} to ${updated.title}'
          : 'Withdrew ${formatMoney(moved)} from ${updated.title}',
    );
    await _loadExtras();
  }

  Future<void> _onMenu(GoalMenuAction action) async {
    switch (action) {
      case GoalMenuAction.edit:
        final updated = await Navigator.push<Goal>(
          context,
          MaterialPageRoute(
            builder: (_) =>
                GoalFormScreen(repository: widget.repository, goal: _goal),
          ),
        );
        if (updated == null || !mounted) return;
        setState(() {
          _goal = updated;
        });
        _showMessage('Goal updated');
      case GoalMenuAction.delete:
        await _delete();
    }
  }

  Future<void> _delete() async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text('Delete “${_goal.title}”?'),
        content: Text(
          _goal.currentAmount > 0
              ? '${formatMoney(_goal.currentAmount)} saved will be returned '
                    'to your balance. Its history is kept.'
              : 'This goal has no money saved. Its history is kept.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            style: TextButton.styleFrom(foregroundColor: AppColors.ink),
            child: const Text('Cancel'),
          ),
          TextButton(
            key: const ValueKey('confirm_delete_button'),
            onPressed: () => Navigator.pop(context, true),
            style: TextButton.styleFrom(foregroundColor: AppColors.expenseRed),
            child: const Text('Delete'),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;

    final messenger = ScaffoldMessenger.of(context);
    try {
      final refunded = await widget.repository.deleteWithRefund(_goal.id);
      if (!mounted) return;
      Navigator.pop(context);
      messenger
        ..hideCurrentSnackBar()
        ..showSnackBar(
          SnackBar(
            content: Text(
              refunded > 0
                  ? 'Goal deleted · ${formatMoney(refunded)} refunded'
                  : 'Goal deleted',
            ),
          ),
        );
    } catch (error) {
      if (mounted) _showMessage(failureMessage(error));
    }
  }

  void _showMessage(String message) {
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(SnackBar(content: Text(message)));
  }

  @override
  Widget build(BuildContext context) {
    final historyError = _historyError;
    return Scaffold(
      body: StatusBarIcons(
        light: true,
        child: ListView(
          padding: EdgeInsets.only(
            bottom: MediaQuery.paddingOf(context).bottom + 32,
          ),
          children: [
            GoalDetailsHero(
              goal: _goal,
              onBack: () => Navigator.maybePop(context),
              onMenu: _onMenu,
            ),
            Padding(
              padding: const EdgeInsets.symmetric(
                horizontal: AppDimens.screenPadding,
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const SizedBox(height: 24),
                  Row(
                    children: [
                      Expanded(
                        child: PrimaryButton(
                          key: const ValueKey('add_money_button'),
                          label: 'Add money',
                          icon: Icons.add,
                          onPressed: () => _moveMoney(MoneyAction.add),
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: SecondaryButton(
                          key: const ValueKey('withdraw_button'),
                          label: 'Withdraw',
                          icon: Icons.remove,
                          onPressed: _goal.currentAmount > 0
                              ? () => _moveMoney(MoneyAction.withdraw)
                              : null,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 28),
                  const Text('Details', style: AppText.sectionTitle),
                  const SizedBox(height: 16),
                  GoalInfoCard(goal: _goal),
                  const SizedBox(height: 28),
                  const Text('History', style: AppText.sectionTitle),
                  const SizedBox(height: 16),
                  if (historyError != null)
                    ErrorBanner(error: historyError, onRetry: _loadExtras)
                  else
                    GoalHistoryCard(transactions: _history),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}
