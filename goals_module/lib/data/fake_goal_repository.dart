import 'goal.dart';
import 'goal_failure.dart';
import 'goal_repository.dart';
import 'goal_transaction.dart';

/// In-memory [GoalRepository] for building the UI without a back end.
///
/// Follows the same money rules as the SQL functions in `supabase/`.
class FakeGoalRepository implements GoalRepository {
  FakeGoalRepository({
    this.delay = const Duration(milliseconds: 400),
    this._balance = 2500,
  });

  /// Simulated network delay, so that loading states are visible.
  final Duration delay;

  double _balance;
  int _nextGoalId = 4;
  int _nextTransactionId = 1;

  final List<Goal> _goals = [
    Goal(
      id: 3,
      title: 'New Laptop',
      description: 'For the graduation project',
      targetAmount: 1200,
      currentAmount: 450,
      deadline: DateTime(2027, 6, 1),
      icon: 'laptop',
      color: '#3F51B5',
      category: 'Tech',
    ),
    const Goal(
      id: 2,
      title: 'Emergency Fund',
      targetAmount: 1000,
      currentAmount: 1150,
      icon: 'savings',
      color: '#166B4F',
      category: 'Savings',
    ),
    Goal(
      id: 1,
      title: 'Summer Trip',
      targetAmount: 3000,
      deadline: DateTime(2027, 7, 15),
      icon: 'flight',
      color: '#C96A12',
      category: 'Travel',
    ),
  ];

  final Map<int, List<GoalTransaction>> _history = {};

  @override
  Future<List<Goal>> getGoals() async {
    await Future<void>.delayed(delay);
    return List.of(_goals);
  }

  @override
  Future<Goal> createGoal(GoalDraft draft) async {
    await Future<void>.delayed(delay);
    final goal = _fromDraft(_nextGoalId++, draft, 0);
    _goals.insert(0, goal);
    return goal;
  }

  @override
  Future<Goal> updateGoal(int goalId, GoalDraft draft) async {
    await Future<void>.delayed(delay);
    final index = _indexOf(goalId);
    return _goals[index] = _fromDraft(
      goalId,
      draft,
      _goals[index].currentAmount,
    );
  }

  @override
  Future<Goal> contribute(int goalId, double amount) async {
    await Future<void>.delayed(delay);
    _checkAmount(amount);
    final index = _indexOf(goalId);
    if (_balance < amount) {
      throw const GoalFailure(GoalFailureType.insufficientBalance);
    }
    return _move(index, amount, isContribution: true);
  }

  @override
  Future<Goal> withdraw(int goalId, double amount) async {
    await Future<void>.delayed(delay);
    _checkAmount(amount);
    final index = _indexOf(goalId);
    if (_goals[index].currentAmount < amount) {
      throw const GoalFailure(GoalFailureType.insufficientGoalFunds);
    }
    return _move(index, amount, isContribution: false);
  }

  @override
  Future<double> deleteWithRefund(int goalId) async {
    await Future<void>.delayed(delay);
    final goal = _goals.removeAt(_indexOf(goalId));
    _history.remove(goalId);
    _balance += goal.currentAmount;
    return goal.currentAmount;
  }

  @override
  Future<List<GoalTransaction>> history(int goalId) async {
    await Future<void>.delayed(delay);
    return List.of(_history[goalId] ?? const []);
  }

  @override
  Future<double> getBalance() async {
    await Future<void>.delayed(delay);
    return _balance;
  }

  void _checkAmount(double amount) {
    if (amount <= 0) throw const GoalFailure(GoalFailureType.invalidAmount);
  }

  int _indexOf(int goalId) {
    final index = _goals.indexWhere((goal) => goal.id == goalId);
    if (index < 0) throw const GoalFailure(GoalFailureType.goalNotFound);
    return index;
  }

  Goal _move(int index, double amount, {required bool isContribution}) {
    final old = _goals[index];
    final change = isContribution ? amount : -amount;
    final label = isContribution ? 'Goal Contribution' : 'Goal Withdrawal';
    final now = DateTime.now();
    _balance -= change;
    _history
        .putIfAbsent(old.id, () => [])
        .insert(
          0,
          GoalTransaction(
            id: _nextTransactionId++,
            isContribution: isContribution,
            amount: amount,
            title: '$label: ${old.title}',
            date: DateTime(now.year, now.month, now.day),
            time: formatTime(now),
          ),
        );
    return _goals[index] = Goal(
      id: old.id,
      title: old.title,
      description: old.description,
      targetAmount: old.targetAmount,
      currentAmount: old.currentAmount + change,
      deadline: old.deadline,
      icon: old.icon,
      color: old.color,
      category: old.category,
    );
  }

  Goal _fromDraft(int id, GoalDraft draft, double currentAmount) => Goal(
    id: id,
    title: draft.title.trim(),
    description: draft.description.trim(),
    targetAmount: draft.targetAmount,
    currentAmount: currentAmount,
    deadline: draft.deadline,
    icon: draft.icon,
    color: draft.color,
    category: draft.category,
  );
}
