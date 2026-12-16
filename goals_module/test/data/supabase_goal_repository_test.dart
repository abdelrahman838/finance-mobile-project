import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/data/goal.dart';
import 'package:goals_module/data/goal_failure.dart';
import 'package:goals_module/data/supabase_goal_repository.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:supabase/supabase.dart';

const goalRow = {
  'goal_id': 5,
  'user_id': 'user-1',
  'title': 'Laptop',
  'description': '',
  'target_amount': 1200,
  'current_amount': 150,
  'deadline': null,
  'icon': null,
  'color': null,
  'category': null,
};

Matcher throwsFailure(GoalFailureType type) =>
    throwsA(isA<GoalFailure>().having((f) => f.type, 'type', type));

void main() {
  late http.Request sent;

  SupabaseGoalRepository repositoryReplying(
    Object? body, {
    int status = 200,
    Future<String?> Function()? accessToken,
  }) {
    final client = SupabaseClient(
      'https://example.test',
      'anon-key',
      accessToken: accessToken ?? () async => 'user-token',
      httpClient: MockClient((request) async {
        sent = request;
        return http.Response(
          jsonEncode(body),
          status,
          request: request,
          headers: {'content-type': 'application/json'},
        );
      }),
    );
    addTearDown(client.dispose);
    return SupabaseGoalRepository(client, currentUserId: () async => 'user-1');
  }

  test('requests carry the access token supplied by the host app', () async {
    final goals = await repositoryReplying([goalRow]).getGoals();

    expect(goals.single.title, 'Laptop');
    expect(sent.url.path, '/rest/v1/goals');
    expect(sent.headers['Authorization'], 'Bearer user-token');
  });

  test('creating a goal sends the owner', () async {
    await repositoryReplying(
      goalRow,
      status: 201,
    ).createGoal(const GoalDraft(title: 'Laptop', targetAmount: 1200));

    final body = jsonDecode(sent.body) as Map<String, dynamic>;
    expect(body['user_id'], 'user-1');
    expect(body['target_amount'], 1200);
  });

  test('contributing calls the SQL function with a local timestamp', () async {
    final goal = await repositoryReplying(goalRow).contribute(5, 150);

    expect(goal.currentAmount, 150);
    expect(sent.url.path, '/rest/v1/rpc/contribute_to_goal');
    final body = jsonDecode(sent.body) as Map<String, dynamic>;
    expect(body['p_goal_id'], 5);
    expect(body['p_amount'], 150);
    expect(body['p_date'], matches(r'^\d{4}-\d{2}-\d{2}$'));
    expect(body['p_time'], matches(r'^\d{2}:\d{2}$'));
  });

  test('deleting returns the refund', () async {
    expect(await repositoryReplying(150).deleteWithRefund(5), 150.0);
    expect(sent.url.path, '/rest/v1/rpc/delete_goal_with_refund');
  });

  test('editing a goal that is gone reports goalNotFound', () async {
    await expectLater(
      repositoryReplying([])
          .updateGoal(5, const GoalDraft(title: 'x', targetAmount: 1)),
      throwsFailure(GoalFailureType.goalNotFound),
    );
  });

  test('database errors become readable failures', () async {
    const cases = {
      'INSUFFICIENT_BALANCE: Available balance (5.00) is less than ...':
          GoalFailureType.insufficientBalance,
      'INSUFFICIENT_GOAL_FUNDS: Goal only has 5.00 saved':
          GoalFailureType.insufficientGoalFunds,
      'GOAL_NOT_FOUND': GoalFailureType.goalNotFound,
      'something else': GoalFailureType.unknown,
    };
    for (final MapEntry(key: message, value: type) in cases.entries) {
      final repository = repositoryReplying({
        'code': 'P0001',
        'message': message,
      }, status: 400);
      await expectLater(repository.contribute(5, 10), throwsFailure(type));
    }
  });

  test('an expired token reports notAuthenticated', () async {
    final repository = repositoryReplying({
      'code': 'PGRST303',
      'message': 'JWT expired',
    }, status: 401);
    await expectLater(
      repository.getGoals(),
      throwsFailure(GoalFailureType.notAuthenticated),
    );
  });

  test('a failure from the token callback reaches the caller', () async {
    final repository = repositoryReplying(
      [],
      accessToken: () async =>
          throw const GoalFailure(GoalFailureType.notAuthenticated),
    );
    await expectLater(
      repository.getGoals(),
      throwsFailure(GoalFailureType.notAuthenticated),
    );
  });

  test('a connection error reports network', () async {
    final client = SupabaseClient(
      'https://example.test',
      'anon-key',
      accessToken: () async => 'user-token',
      httpClient: MockClient((_) async => throw http.ClientException('down')),
    );
    addTearDown(client.dispose);
    final repository = SupabaseGoalRepository(
      client,
      currentUserId: () async => 'user-1',
    );
    await expectLater(
      repository.contribute(5, 10),
      throwsFailure(GoalFailureType.network),
    );
  });
}
