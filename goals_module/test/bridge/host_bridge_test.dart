import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/bridge/host_bridge.dart';
import 'package:goals_module/data/fake_goal_repository.dart';
import 'package:goals_module/data/goal_failure.dart';
import 'package:goals_module/data/supabase_goal_repository.dart';
import 'package:goals_module/main.dart';

void main() {
  final binding = TestWidgetsFlutterBinding.ensureInitialized();
  const bridge = HostBridge();

  void hostReplies(Future<Object?> Function(MethodCall call)? handler) {
    binding.defaultBinaryMessenger.setMockMethodCallHandler(
      HostBridge.channel,
      handler,
    );
  }

  tearDown(() => hostReplies(null));

  test('reads the config and session from the host', () async {
    hostReplies(
      (call) async => switch (call.method) {
        'getConfig' => {'url': 'https://example.test', 'anonKey': 'anon'},
        'getSession' => {'accessToken': 'token', 'userId': 'user-1'},
        _ => null,
      },
    );

    expect((await bridge.getConfig())!.url, 'https://example.test');
    final session = await bridge.getSession();
    expect(session.accessToken, 'token');
    expect(session.userId, 'user-1');
    expect(await createRepository(bridge), isA<SupabaseGoalRepository>());
  });

  test('falls back to sample data when there is no host', () async {
    expect(await bridge.getConfig(), isNull);
    expect(await createRepository(bridge), isA<FakeGoalRepository>());
  });

  test('a missing session becomes a notAuthenticated failure', () async {
    hostReplies(
      (_) async => throw PlatformException(code: 'NOT_AUTHENTICATED'),
    );

    await expectLater(
      bridge.getSession(),
      throwsA(
        isA<GoalFailure>().having(
          (f) => f.type,
          'type',
          GoalFailureType.notAuthenticated,
        ),
      ),
    );
  });
}
