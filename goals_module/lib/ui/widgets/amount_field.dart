import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../theme/app_theme.dart';
import 'form_field_box.dart';

/// Like `AmountInputField` in the Kotlin app: "$", a big number and a USD chip.
class AmountField extends StatelessWidget {
  const AmountField({
    super.key,
    required this.controller,
    this.label = 'Amount',
    this.errorText,
    this.onChanged,
    this.autofocus = false,
    this.fieldKey,
  });

  final TextEditingController controller;
  final String label;
  final String? errorText;
  final ValueChanged<String>? onChanged;
  final bool autofocus;

  /// Key for the inner [TextField], for tests.
  final Key? fieldKey;

  /// Digits with at most one dot and two decimals.
  static final allowedInput = RegExp(r'^\d*\.?\d{0,2}$');

  @override
  Widget build(BuildContext context) {
    return FormFieldBox(
      label: label,
      errorText: errorText,
      height: AppDimens.amountFieldHeight,
      child: Row(
        children: [
          Text(
            r'$',
            style: AppText.amountInput.copyWith(color: AppColors.inkMuted),
          ),
          const SizedBox(width: 8),
          Expanded(
            child: TextField(
              key: fieldKey,
              controller: controller,
              onChanged: onChanged,
              autofocus: autofocus,
              style: AppText.amountInput,
              keyboardType: const TextInputType.numberWithOptions(
                decimal: true,
              ),
              inputFormatters: [
                TextInputFormatter.withFunction(
                  (oldValue, newValue) => allowedInput.hasMatch(newValue.text)
                      ? newValue
                      : oldValue,
                ),
              ],
              decoration: InputDecoration.collapsed(
                hintText: '0.00',
                hintStyle: AppText.amountInput.copyWith(
                  color: AppColors.inkHint,
                ),
              ),
            ),
          ),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
            decoration: BoxDecoration(
              color: AppColors.green100,
              borderRadius: BorderRadius.circular(16),
            ),
            child: const Text(
              'USD',
              style: TextStyle(
                color: AppColors.green700,
                fontSize: 13,
                fontWeight: FontWeight.bold,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
