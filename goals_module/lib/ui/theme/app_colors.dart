import 'package:material_ui/material_ui.dart';

/// Same colors as the Kotlin app: `ui/theme/Color.kt`, plus the private
/// dark-card colors from `DashboardScreen.kt` and `AddTransactionScreen.kt`.
abstract final class AppColors {
  // Brand greens
  static const green700 = Color(0xFF166B4F);
  static const green800 = Color(0xFF0F5640);
  static const green500 = Color(0xFF1E8A5F);
  static const green100 = Color(0xFFDCEFE5);
  static const lime = Color(0xFFC8F169);

  // Text
  static const ink = Color(0xFF121A16);
  static const inkMuted = Color(0xFF6B736E);
  static const inkLabel = Color(0xFF5C6560);
  static const inkHint = Color(0xFF9AA19C);

  // Surfaces & borders
  static const background = Color(0xFFF3F5F1);
  static const surface = Color(0xFFFFFFFF);
  static const surfaceDark = Color(0xFF131B16);
  static const chipGray = Color(0xFFE9ECE6);
  static const outline = Color(0xFFE3E7E2);

  // On the dark header
  static const cardDark = Color(0xFF262E29);
  static const barDark = Color(0xFF3A423D);
  static const onDarkMuted = Color(0xFF8A938D);
  static const selectedIconBackground = Color(0xFF2D362F);

  // Status
  static const errorRed = Color(0xFFC6423A);
  static const expenseRed = Color(0xFFE03B3B);
  static const expenseRedSoft = Color(0xFFFCE8E6);
  static const orange = Color(0xFFC96A12);
  static const peach = Color(0xFFFDEBD9);
}
