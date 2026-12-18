import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import '../theme/app_theme.dart';

/// Uppercase label above a form field, e.g. "GOAL TITLE".
class FieldLabel extends StatelessWidget {
  const FieldLabel(this.text, {super.key});

  final String text;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(left: 4),
      child: Text(text.toUpperCase(), style: AppText.fieldLabel),
    );
  }
}

/// Label, white box with a 2dp green border (red on error) and an error line.
///
/// The box's content is up to the caller; see [BorderedTextField].
class FormFieldBox extends StatelessWidget {
  const FormFieldBox({
    super.key,
    required this.label,
    required this.child,
    this.errorText,
    this.height = AppDimens.textFieldHeight,
  });

  final String label;
  final Widget child;
  final String? errorText;
  final double height;

  @override
  Widget build(BuildContext context) {
    final error = errorText;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        FieldLabel(label),
        const SizedBox(height: AppDimens.labelGap),
        Container(
          height: height,
          padding: const EdgeInsets.symmetric(horizontal: 16),
          decoration: BoxDecoration(
            color: AppColors.surface,
            borderRadius: BorderRadius.circular(AppDimens.fieldRadius),
            border: Border.all(
              color: error != null ? AppColors.expenseRed : AppColors.green700,
              width: AppDimens.fieldBorder,
            ),
          ),
          child: child,
        ),
        if (error != null) ...[
          const SizedBox(height: AppDimens.labelGap),
          Padding(
            padding: const EdgeInsets.only(left: 4),
            child: Text(error, style: AppText.fieldError),
          ),
        ],
      ],
    );
  }
}

/// A one-line text field inside a [FormFieldBox], with a leading icon and an
/// optional clear button.
class BorderedTextField extends StatelessWidget {
  const BorderedTextField({
    super.key,
    required this.label,
    required this.controller,
    required this.icon,
    this.hint,
    this.errorText,
    this.maxLength,
    this.showClear = false,
    this.onChanged,
    this.textInputAction = TextInputAction.next,
    this.fieldKey,
  });

  final String label;
  final TextEditingController controller;
  final IconData icon;
  final String? hint;
  final String? errorText;
  final int? maxLength;
  final bool showClear;
  final ValueChanged<String>? onChanged;
  final TextInputAction textInputAction;

  /// Key for the inner [TextField], for tests.
  final Key? fieldKey;

  @override
  Widget build(BuildContext context) {
    return FormFieldBox(
      label: label,
      errorText: errorText,
      child: Row(
        children: [
          Icon(icon, size: 20, color: AppColors.inkMuted),
          const SizedBox(width: 12),
          Expanded(
            child: TextField(
              key: fieldKey,
              controller: controller,
              onChanged: onChanged,
              style: AppText.fieldInput,
              textInputAction: textInputAction,
              textCapitalization: TextCapitalization.sentences,
              inputFormatters: [
                if (maxLength != null)
                  LengthLimitingTextInputFormatter(maxLength),
              ],
              decoration: InputDecoration.collapsed(
                hintText: hint,
                hintStyle: AppText.fieldInput.copyWith(
                  color: AppColors.inkHint,
                ),
              ),
            ),
          ),
          if (showClear)
            ListenableBuilder(
              listenable: controller,
              builder: (context, _) => controller.text.isEmpty
                  ? const SizedBox.shrink()
                  : IconButton(
                      tooltip: 'Clear',
                      visualDensity: VisualDensity.compact,
                      icon: const Icon(
                        Icons.close,
                        size: 20,
                        color: AppColors.inkMuted,
                      ),
                      onPressed: () {
                        controller.clear();
                        onChanged?.call('');
                      },
                    ),
            ),
        ],
      ),
    );
  }
}
