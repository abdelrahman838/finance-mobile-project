import 'package:material_ui/material_ui.dart';

import 'theme/app_colors.dart';

/// An icon a user can pick for a goal, with the tint and background the
/// Kotlin app uses for the matching transaction category.
class GoalIconStyle {
  const GoalIconStyle(
    this.key,
    this.label,
    this.icon,
    this.tint,
    this.background,
  );

  /// Stored in `goals.icon`.
  final String key;
  final String label;
  final IconData icon;
  final Color tint;
  final Color background;
}

const _blue = Color(0xFF3B6FD8);
const _blueSoft = Color(0xFFE3ECFB);
const _purple = Color(0xFF6A4BD1);
const _purpleSoft = Color(0xFFECE7FB);
const _pink = Color(0xFFC2417A);
const _pinkSoft = Color(0xFFFBE5EF);
const _teal = Color(0xFF1F8A9B);
const _tealSoft = Color(0xFFDDF2F4);
const _red = Color(0xFFD13B3B);

/// Icons offered in the goal form, in picker order.
const goalIcons = [
  GoalIconStyle(
    'savings',
    'Savings',
    Icons.savings_outlined,
    AppColors.green700,
    AppColors.green100,
  ),
  GoalIconStyle(
    'shield',
    'Safety',
    Icons.shield_outlined,
    AppColors.green700,
    AppColors.green100,
  ),
  GoalIconStyle('laptop', 'Tech', Icons.laptop_outlined, _blue, _blueSoft),
  GoalIconStyle(
    'headphones',
    'Audio',
    Icons.headphones_outlined,
    _blue,
    _blueSoft,
  ),
  GoalIconStyle('flight', 'Travel', Icons.flight_outlined, _teal, _tealSoft),
  GoalIconStyle('car', 'Car', Icons.directions_car_outlined, _blue, _blueSoft),
  GoalIconStyle('home', 'Home', Icons.home_outlined, _purple, _purpleSoft),
  GoalIconStyle('school', 'Study', Icons.school_outlined, _purple, _purpleSoft),
  GoalIconStyle('gift', 'Gift', Icons.card_giftcard_outlined, _pink, _pinkSoft),
  GoalIconStyle(
    'health',
    'Health',
    Icons.favorite_border,
    _red,
    AppColors.expenseRedSoft,
  ),
  GoalIconStyle(
    'shopping',
    'Shopping',
    Icons.shopping_bag_outlined,
    AppColors.orange,
    AppColors.peach,
  ),
];

/// The style for an icon key from the database. Unknown keys get [goalIcons]
/// first entry, so goals made elsewhere still render.
GoalIconStyle goalIconStyle(String? key) {
  final normalized = key?.trim().toLowerCase();
  return goalIcons.firstWhere(
    (style) => style.key == normalized,
    orElse: () => goalIcons.first,
  );
}

/// Colors offered in the goal form, stored in `goals.color`.
const goalColorHexes = [
  '#166B4F',
  '#4CAF50',
  '#2196F3',
  '#FF9800',
  '#C2417A',
  '#6A4BD1',
];

/// Parses `#RRGGBB` or `RRGGBB`. Anything else gives the brand green.
Color goalColor(String? hex) {
  final digits = hex?.trim().replaceFirst('#', '');
  if (digits == null || digits.length != 6) return AppColors.green700;
  final value = int.tryParse(digits, radix: 16);
  if (value == null) return AppColors.green700;
  return Color(0xFF000000 | value);
}

/// Categories offered in the goal form.
const goalCategories = [
  'Savings',
  'Tech',
  'Travel',
  'Home',
  'Education',
  'Health',
  'Other',
];
