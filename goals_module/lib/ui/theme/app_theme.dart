import 'package:material_ui/material_ui.dart';

/// Same colors as `ui/theme/Color.kt` in the Kotlin app.
abstract final class AppColors {
  static const green700 = Color(0xFF166B4F);
  static const green100 = Color(0xFFDCEFE5);
  static const lime = Color(0xFFC8F169);
  static const ink = Color(0xFF121A16);
  static const inkMuted = Color(0xFF6B736E);
  static const background = Color(0xFFF3F5F1);
  static const surface = Color(0xFFFFFFFF);
  static const outline = Color(0xFFE3E7E2);
  static const errorRed = Color(0xFFC6423A);
  static const orange = Color(0xFFC96A12);
}

final ThemeData appTheme = ThemeData(
  colorScheme: ColorScheme.fromSeed(
    seedColor: AppColors.green700,
    primary: AppColors.green700,
    surface: AppColors.surface,
    error: AppColors.errorRed,
  ),
  scaffoldBackgroundColor: AppColors.background,
);
