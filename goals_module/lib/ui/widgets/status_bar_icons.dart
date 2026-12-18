import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

/// Light status bar icons over a dark header, dark icons otherwise, like
/// `LightStatusBarIcons()` in the Kotlin dashboard.
///
/// Must cover the top of the screen to take effect.
class StatusBarIcons extends StatelessWidget {
  const StatusBarIcons({super.key, required this.light, required this.child});

  final bool light;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    final style = light
        ? SystemUiOverlayStyle.light
        : SystemUiOverlayStyle.dark;
    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: style.copyWith(statusBarColor: Colors.transparent),
      child: child,
    );
  }
}
