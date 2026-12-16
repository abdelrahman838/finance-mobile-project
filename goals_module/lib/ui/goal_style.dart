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

/// Every icon a goal can show. Includes keys only seen in older data, such as
/// `headphones` from the seed script.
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
  GoalIconStyle(
    'other',
    'Other',
    Icons.more_horiz,
    AppColors.inkMuted,
    AppColors.background,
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

/// A goal category: what the user picks in the form, like the category cards
/// in the Kotlin Add Transaction screen. Picking one also sets the goal's icon.
class GoalCategory {
  const GoalCategory(this.label, this.iconKey);

  /// Stored in `goals.category`.
  final String label;

  /// Stored in `goals.icon`; see [goalIcons].
  final String iconKey;
}

/// Categories offered in the goal form, in picker order.
const goalCategories = [
  GoalCategory('Savings', 'savings'),
  GoalCategory('Emergency', 'shield'),
  GoalCategory('Travel', 'flight'),
  GoalCategory('Tech', 'laptop'),
  GoalCategory('Car', 'car'),
  GoalCategory('Home', 'home'),
  GoalCategory('Education', 'school'),
  GoalCategory('Health', 'health'),
  GoalCategory('Gift', 'gift'),
  GoalCategory('Shopping', 'shopping'),
  GoalCategory('Other', 'other'),
];

/// The picker card that matches a stored goal: same label and icon first,
/// then the same label, then the same icon. Null when nothing matches.
GoalCategory? goalCategoryFor({String? category, String? icon}) {
  final label = category?.trim().toLowerCase();
  final key = icon?.trim().toLowerCase();
  bool sameLabel(GoalCategory c) => c.label.toLowerCase() == label;
  for (final test in <bool Function(GoalCategory)>[
    (c) => sameLabel(c) && c.iconKey == key,
    sameLabel,
    (c) => c.iconKey == key,
  ]) {
    for (final c in goalCategories) {
      if (test(c)) return c;
    }
  }
  return null;
}
