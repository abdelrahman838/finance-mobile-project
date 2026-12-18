import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/ui/goal_style.dart';
import 'package:goals_module/ui/theme/app_colors.dart';
import 'package:material_ui/material_ui.dart';

void main() {
  test('every icon key in the seed data has its own icon', () {
    for (final key in ['shield', 'headphones', 'flight', 'laptop']) {
      expect(goalIconStyle(key).key, key);
    }
  });

  test('icon keys ignore case and spaces', () {
    expect(goalIconStyle(' Laptop ').icon, Icons.laptop_outlined);
  });

  test('unknown or missing icon keys fall back to savings', () {
    expect(goalIconStyle('rocket').key, 'savings');
    expect(goalIconStyle(null).key, 'savings');
  });

  test('icon keys are unique', () {
    final keys = goalIcons.map((style) => style.key).toSet();
    expect(keys.length, goalIcons.length);
  });

  test('goalColor parses hex with or without #', () {
    expect(goalColor('#4CAF50'), const Color(0xFF4CAF50));
    expect(goalColor('2196F3'), const Color(0xFF2196F3));
  });

  test('goalColor falls back to brand green', () {
    expect(goalColor(null), AppColors.green700);
    expect(goalColor('#12'), AppColors.green700);
    expect(goalColor('#GGGGGG'), AppColors.green700);
  });

  test('every category has its own icon', () {
    for (final category in goalCategories) {
      expect(goalIconStyle(category.iconKey).key, category.iconKey);
    }
  });

  group('goalCategoryFor', () {
    test('prefers the card with the same label and icon', () {
      expect(
        goalCategoryFor(category: 'Travel', icon: 'flight')!.label,
        'Travel',
      );
    });

    test('falls back to the label, then the icon', () {
      // Seed data: "Emergency Fund" is category Savings with a shield icon.
      expect(
        goalCategoryFor(category: 'savings', icon: 'shield')!.label,
        'Savings',
      );
      expect(
        goalCategoryFor(category: 'Gadgets', icon: 'laptop')!.label,
        'Tech',
      );
    });

    test('is null when nothing matches', () {
      expect(goalCategoryFor(category: 'Gadgets', icon: 'headphones'), isNull);
      expect(goalCategoryFor(), isNull);
    });
  });
}
