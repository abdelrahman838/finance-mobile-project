import 'package:flutter/services.dart';

import '../data/goal_failure.dart';

/// Supabase project settings, owned by the Kotlin app.
typedef HostConfig = ({String url, String anonKey});

/// The logged-in user's session, owned by the Kotlin app.
typedef HostSession = ({String accessToken, String userId});

/// Asks the Kotlin app for its configuration and login session.
///
/// The other end is `GoalsActivity.kt`. The channel name, method names and map
/// keys must match on both sides.
class HostBridge {
  const HostBridge();

  static const channel = MethodChannel('mobilefinance/bridge');

  /// Returns null when Flutter runs on its own, without the Kotlin app.
  Future<HostConfig?> getConfig() async {
    try {
      final config = await channel.invokeMapMethod<String, String>('getConfig');
      return (url: config!['url']!, anonKey: config['anonKey']!);
    } on MissingPluginException {
      return null;
    }
  }

  /// Returns the current session. Kotlin refreshes the token when it expires,
  /// so call this for every request instead of keeping the result.
  Future<HostSession> getSession() async {
    try {
      final session = await channel.invokeMapMethod<String, String>(
        'getSession',
      );
      return (
        accessToken: session!['accessToken']!,
        userId: session['userId']!,
      );
    } on PlatformException catch (error) {
      throw GoalFailure(
        error.code == 'NOT_AUTHENTICATED'
            ? GoalFailureType.notAuthenticated
            : GoalFailureType.network,
      );
    }
  }
}
