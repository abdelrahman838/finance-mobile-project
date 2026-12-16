import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/ui/format.dart';

void main() {
  group('formatMoney', () {
    test('shows cents for small amounts', () {
      expect(formatMoney(84.2), r'$84.20');
      expect(formatMoney(0), r'$0.00');
    });

    test('hides cents for whole amounts from 1,000', () {
      expect(formatMoney(4820), r'$4,820');
      expect(formatMoney(1234567), r'$1,234,567');
    });

    test('keeps cents for large amounts that have them', () {
      expect(formatMoney(4820.5), r'$4,820.50');
    });

    test('puts the sign before the dollar', () {
      expect(formatMoney(-12), r'-$12.00');
    });

    test('can force cents on or off', () {
      expect(formatMoney(5000, withCents: true), r'$5,000.00');
      expect(formatMoney(12.4, withCents: false), r'$12');
    });
  });

  test('splitMoney separates the cents', () {
    final parts = splitMoney(7000.42);
    expect(parts.whole, r'$7,000');
    expect(parts.cents, '.42');
  });

  test('parseAmount rejects text', () {
    expect(parseAmount('12.5'), 12.5);
    expect(parseAmount(' 3 '), 3);
    expect(parseAmount('abc'), isNull);
    expect(parseAmount(''), isNull);
  });

  group('dates', () {
    final now = DateTime(2026, 12, 16, 15, 30);

    test('formatShortDate adds the year only when it differs', () {
      expect(formatShortDate(DateTime(2026, 3, 4), now: now), 'Mar 4');
      expect(formatShortDate(DateTime(2027, 3, 4), now: now), 'Mar 4, 2027');
    });

    test('formatRelativeDate', () {
      expect(formatRelativeDate(DateTime(2026, 12, 16), now: now), 'Today');
      expect(formatRelativeDate(DateTime(2026, 12, 15), now: now), 'Yesterday');
      expect(formatRelativeDate(DateTime(2026, 12, 1), now: now), 'Dec 1');
    });

    test('deadlineStatus', () {
      expect(deadlineStatus(null, now: now), 'No deadline');
      expect(deadlineStatus(DateTime(2026, 12, 16), now: now), 'Due today');
      expect(deadlineStatus(DateTime(2026, 12, 17), now: now), '1 day left');
      expect(deadlineStatus(DateTime(2026, 12, 28), now: now), '12 days left');
      expect(
        deadlineStatus(DateTime(2026, 12, 13), now: now),
        'Overdue by 3 days',
      );
    });

    test('isOverdue ignores the time of day', () {
      expect(isOverdue(DateTime(2026, 12, 16), now: now), isFalse);
      expect(isOverdue(DateTime(2026, 12, 15), now: now), isTrue);
      expect(isOverdue(null, now: now), isFalse);
    });
  });

  test('formatPercent can go over 100', () {
    expect(formatPercent(450, 1200), '37%');
    expect(formatPercent(1150, 1000), '114%');
    expect(formatPercent(5, 0), '0%');
  });
}
