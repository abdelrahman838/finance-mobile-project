enum GoalFailureType {
  notAuthenticated,
  invalidAmount,
  goalNotFound,
  insufficientBalance,
  insufficientGoalFunds,
  network,
  unknown,
}

/// The only exception a `GoalRepository` throws.
///
/// The UI can show [message] to the user as is.
class GoalFailure implements Exception {
  const GoalFailure(this.type);

  final GoalFailureType type;

  String get message => switch (type) {
    GoalFailureType.notAuthenticated =>
      'Your session has expired. Please log in again.',
    GoalFailureType.invalidAmount => 'Enter an amount greater than zero.',
    GoalFailureType.goalNotFound => 'This goal no longer exists.',
    GoalFailureType.insufficientBalance =>
      "You don't have enough balance for this.",
    GoalFailureType.insufficientGoalFunds =>
      "This goal doesn't have that much saved.",
    GoalFailureType.network =>
      "Couldn't reach the server. Check your connection and try again.",
    GoalFailureType.unknown => 'Something went wrong. Please try again.',
  };

  @override
  String toString() => 'GoalFailure(${type.name})';
}
