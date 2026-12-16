import 'package:flutter_test/flutter_test.dart';
import 'package:goals_module/main.dart';

void main() {
  testWidgets('opens on the goals screen', (tester) async {
    await tester.pumpWidget(const GoalsApp());

    expect(find.text('Goals'), findsOneWidget);
  });
}
