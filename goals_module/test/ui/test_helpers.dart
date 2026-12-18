import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/ui/theme/app_theme.dart';
import 'package:material_ui/material_ui.dart';

/// Gives the test a typical phone screen.
void usePhoneScreen(WidgetTester tester) {
  tester.view.physicalSize = const Size(1080, 2400);
  tester.view.devicePixelRatio = 2.625;
  addTearDown(tester.view.reset);
}

/// Wraps [child] in the app theme.
Widget themed(Widget child) => MaterialApp(theme: appTheme, home: child);

/// Lets fake-repository delays finish, then settles animations.
Future<void> settle(WidgetTester tester) async {
  await tester.pump(const Duration(seconds: 1));
  await tester.pumpAndSettle();
}
