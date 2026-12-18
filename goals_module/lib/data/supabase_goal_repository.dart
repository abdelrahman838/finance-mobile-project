import 'dart:async';

import 'package:http/http.dart' show ClientException;
import 'package:supabase/supabase.dart';

import 'goal.dart';
import 'goal_failure.dart';
import 'goal_repository.dart';
import 'goal_transaction.dart';

/// [GoalRepository] backed by the Supabase project shared with the Kotlin app.
///
/// Row Level Security limits every query to the logged-in user. Money only
/// moves through the SQL functions described in `SUPABASE_CONTRACT.md`.
class SupabaseGoalRepository implements GoalRepository {
  SupabaseGoalRepository(this._client, {required this.currentUserId});

  final SupabaseClient _client;

  /// Returns the logged-in user's id. Needed when inserting a goal.
  final Future<String> Function() currentUserId;

  @override
  Future<List<Goal>> getGoals() => _guard(() async {
    final rows = await _client
        .from('goals')
        .select()
        .order('created_at', ascending: false);
    return rows.map(Goal.fromJson).toList();
  });

  @override
  Future<Goal> createGoal(GoalDraft draft) => _guard(() async {
    final row = await _client
        .from('goals')
        .insert({...draft.toJson(), 'user_id': await currentUserId()})
        .select()
        .single();
    return Goal.fromJson(row);
  });

  @override
  Future<Goal> updateGoal(int goalId, GoalDraft draft) => _guard(() async {
    final rows = await _client
        .from('goals')
        .update(draft.toJson())
        .eq('goal_id', goalId)
        .select();
    if (rows.isEmpty) throw const GoalFailure(GoalFailureType.goalNotFound);
    return Goal.fromJson(rows.single);
  });

  @override
  Future<Goal> contribute(int goalId, double amount) =>
      _moveMoney('contribute_to_goal', goalId, amount);

  @override
  Future<Goal> withdraw(int goalId, double amount) =>
      _moveMoney('withdraw_from_goal', goalId, amount);

  @override
  Future<double> deleteWithRefund(int goalId) => _guard(() async {
    final refund = await _client.rpc<num>(
      'delete_goal_with_refund',
      params: {'p_goal_id': goalId, ..._localDateAndTime()},
    );
    return refund.toDouble();
  });

  @override
  Future<List<GoalTransaction>> history(int goalId) => _guard(() async {
    final rows = await _client
        .from('transactions')
        .select()
        .eq('goal_id', goalId)
        .order('created_at', ascending: false);
    return rows.map(GoalTransaction.fromJson).toList();
  });

  @override
  Future<double> getBalance() => _guard(() async {
    final balance = await _client.rpc<num>('get_user_balance');
    return balance.toDouble();
  });

  Future<Goal> _moveMoney(String function, int goalId, double amount) =>
      _guard(() async {
        final row = await _client.rpc<Map<String, dynamic>>(
          function,
          params: {
            'p_goal_id': goalId,
            'p_amount': amount,
            ..._localDateAndTime(),
          },
        );
        return Goal.fromJson(row);
      });

  /// The database would otherwise record the server's date and time (UTC).
  Map<String, String> _localDateAndTime() {
    final now = DateTime.now();
    return {'p_date': formatDate(now), 'p_time': formatTime(now)};
  }

  Future<T> _guard<T>(Future<T> Function() request) async {
    try {
      return await request();
    } on GoalFailure {
      rethrow;
    } on PostgrestException catch (error) {
      throw GoalFailure(_failureType(error));
    } on ClientException {
      throw const GoalFailure(GoalFailureType.network);
    } on TimeoutException {
      throw const GoalFailure(GoalFailureType.network);
    } catch (_) {
      throw const GoalFailure(GoalFailureType.unknown);
    }
  }

  GoalFailureType _failureType(PostgrestException error) {
    // PostgREST codes for an invalid or expired access token.
    if (const {'PGRST301', 'PGRST302', 'PGRST303'}.contains(error.code)) {
      return GoalFailureType.notAuthenticated;
    }
    // The SQL functions start their message with one of these codes.
    return switch (error.message.split(':').first.trim()) {
      'NOT_AUTHENTICATED' => GoalFailureType.notAuthenticated,
      'INVALID_AMOUNT' => GoalFailureType.invalidAmount,
      'GOAL_NOT_FOUND' => GoalFailureType.goalNotFound,
      'INSUFFICIENT_BALANCE' => GoalFailureType.insufficientBalance,
      'INSUFFICIENT_GOAL_FUNDS' => GoalFailureType.insufficientGoalFunds,
      _ => GoalFailureType.unknown,
    };
  }
}
