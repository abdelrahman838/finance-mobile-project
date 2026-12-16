import 'package:material_ui/material_ui.dart';

import 'app_colors.dart';

/// Text styles taken from the Kotlin screens, so both apps read the same.
abstract final class AppText {
  /// Big amount in the dark header, e.g. the total balance.
  static const heroAmount = TextStyle(
    color: Colors.white,
    fontSize: 46,
    fontWeight: FontWeight.bold,
    letterSpacing: -1,
  );

  /// The ".42" after [heroAmount].
  static const heroCents = TextStyle(
    color: AppColors.onDarkMuted,
    fontSize: 26,
    fontWeight: FontWeight.bold,
    letterSpacing: -1,
  );

  /// "TOTAL BALANCE" above [heroAmount].
  static const overlineOnDark = TextStyle(
    color: AppColors.onDarkMuted,
    fontSize: 13,
    fontWeight: FontWeight.w600,
    letterSpacing: 2,
  );

  static const screenTitle = TextStyle(
    color: AppColors.ink,
    fontSize: 20,
    fontWeight: FontWeight.bold,
  );

  static const screenTitleOnDark = TextStyle(
    color: Colors.white,
    fontSize: 20,
    fontWeight: FontWeight.bold,
  );

  static const sectionTitle = screenTitle;

  static const cardAmountOnDark = TextStyle(
    color: Colors.white,
    fontSize: 19,
    fontWeight: FontWeight.bold,
  );

  static const summaryTitle = TextStyle(
    color: Colors.white,
    fontSize: 18,
    fontWeight: FontWeight.bold,
    height: 22 / 18,
  );

  static const rowTitle = TextStyle(
    color: AppColors.ink,
    fontSize: 16,
    fontWeight: FontWeight.w600,
  );

  static const button = TextStyle(fontSize: 16, fontWeight: FontWeight.w600);

  static const body = TextStyle(
    color: AppColors.ink,
    fontSize: 14,
    fontWeight: FontWeight.w500,
  );

  static const rowSubtitle = TextStyle(color: AppColors.inkMuted, fontSize: 13);

  static const labelOnDark = TextStyle(
    color: AppColors.onDarkMuted,
    fontSize: 13,
  );

  /// Uppercase label above a form field, e.g. "AMOUNT".
  static const fieldLabel = TextStyle(
    color: AppColors.inkMuted,
    fontSize: 12,
    fontWeight: FontWeight.bold,
    letterSpacing: 1,
  );

  /// "CATEGORY" above the category cards: Material `labelSmall` in the
  /// Kotlin theme (`Type.kt`), colored `InkLabel`.
  static const categoryLabel = TextStyle(
    color: AppColors.inkLabel,
    fontSize: 12,
    fontWeight: FontWeight.w600,
    letterSpacing: 1.2,
    height: 16 / 12,
  );

  static const fieldError = TextStyle(
    color: AppColors.expenseRed,
    fontSize: 12,
  );

  static const fieldInput = TextStyle(
    color: AppColors.ink,
    fontSize: 16,
    fontWeight: FontWeight.w500,
  );

  static const amountInput = TextStyle(
    color: AppColors.ink,
    fontSize: 24,
    fontWeight: FontWeight.bold,
  );
}
