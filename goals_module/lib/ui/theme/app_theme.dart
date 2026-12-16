import 'package:material_ui/material_ui.dart';

import 'app_colors.dart';

export 'app_colors.dart';

final ThemeData appTheme = ThemeData(
  colorScheme: ColorScheme.fromSeed(
    seedColor: AppColors.green700,
    primary: AppColors.green700,
    surface: AppColors.surface,
    error: AppColors.errorRed,
  ),
  scaffoldBackgroundColor: AppColors.background,
);
