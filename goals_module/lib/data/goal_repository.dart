import 'goal.dart';
import 'goal_transaction.dart';

/// Everything the UI needs from the back end.
///
/// Every method throws a `GoalFailure` when it fails.
abstract interface class GoalRepository {
  /// All goals of the logged-in user, newest first.
  Future<List<Goal>> getGoals();

  Future<Goal> createGoal(GoalDraft draft);

  Future<Goal> updateGoal(int goalId, GoalDraft draft);

  /// Moves [amount] from the main balance into the goal.
  Future<Goal> contribute(int goalId, double amount);

  /// Moves [amount] from the goal back to the main balance.
  Future<Goal> withdraw(int goalId, double amount);

  /// Deletes the goal and returns the amount refunded to the main balance.
  Future<double> deleteWithRefund(int goalId);

  /// Contributions and withdrawals of one goal, newest first.
  Future<List<GoalTransaction>> history(int goalId);

  /// The user's main balance (income minus expenses).
  Future<double> getBalance();
}
