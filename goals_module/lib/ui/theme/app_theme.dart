import 'package:material_ui/material_ui.dart';

import 'app_colors.dart';
import 'app_dimens.dart';
import 'app_text.dart';

export 'app_colors.dart';
export 'app_dimens.dart';
export 'app_text.dart';

/// Mirrors `MobileFinanceTheme` in `ui/theme/Theme.kt`: light only.
final ThemeData appTheme = ThemeData(
  useMaterial3: true,
  brightness: Brightness.light,
  colorScheme: const ColorScheme(
    brightness: Brightness.light,
    primary: AppColors.green700,
    onPrimary: AppColors.surface,
    primaryContainer: AppColors.green100,
    onPrimaryContainer: AppColors.green800,
    secondary: AppColors.green500,
    onSecondary: AppColors.surface,
    surface: AppColors.surface,
    onSurface: AppColors.ink,
    surfaceContainerHighest: AppColors.background,
    onSurfaceVariant: AppColors.inkMuted,
    outline: AppColors.outline,
    outlineVariant: AppColors.outline,
    error: AppColors.errorRed,
    onError: AppColors.surface,
  ),
  scaffoldBackgroundColor: AppColors.background,
  // The Kotlin app uses clickableNoRipple almost everywhere.
  splashFactory: NoSplash.splashFactory,
  highlightColor: Colors.transparent,
  dividerTheme: const DividerThemeData(
    color: AppColors.outline,
    thickness: 1,
    space: 1,
  ),
  progressIndicatorTheme: const ProgressIndicatorThemeData(
    color: AppColors.green700,
  ),
  textSelectionTheme: const TextSelectionThemeData(
    cursorColor: AppColors.green700,
    selectionHandleColor: AppColors.green700,
  ),
  snackBarTheme: SnackBarThemeData(
    behavior: SnackBarBehavior.floating,
    backgroundColor: AppColors.surfaceDark,
    contentTextStyle: AppText.body.copyWith(color: Colors.white),
    actionTextColor: AppColors.lime,
    shape: RoundedRectangleBorder(
      borderRadius: BorderRadius.circular(AppDimens.iconTileRadius),
    ),
  ),
  dialogTheme: DialogThemeData(
    backgroundColor: AppColors.surface,
    surfaceTintColor: Colors.transparent,
    shape: RoundedRectangleBorder(
      borderRadius: BorderRadius.circular(AppDimens.cardRadius),
    ),
    titleTextStyle: AppText.screenTitle,
    contentTextStyle: AppText.body.copyWith(color: AppColors.inkMuted),
  ),
  bottomSheetTheme: const BottomSheetThemeData(
    backgroundColor: AppColors.surface,
    surfaceTintColor: Colors.transparent,
    showDragHandle: true,
    dragHandleColor: AppColors.outline,
    shape: RoundedRectangleBorder(
      borderRadius: BorderRadius.vertical(
        top: Radius.circular(AppDimens.cardRadius),
      ),
    ),
  ),
  datePickerTheme: const DatePickerThemeData(
    backgroundColor: AppColors.surface,
    surfaceTintColor: Colors.transparent,
  ),
);
