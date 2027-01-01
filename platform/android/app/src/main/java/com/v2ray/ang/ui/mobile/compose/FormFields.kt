package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.v2ray.ang.ui.bento.Bento

@Composable
private fun bentoFieldColors(): androidx.compose.material3.TextFieldColors {
    val c = Bento.colors
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = c.surface,
        unfocusedContainerColor = c.surface,
        disabledContainerColor = c.surface.copy(alpha = 0.55f),
        errorContainerColor = c.surface,
        focusedBorderColor = c.lime,
        unfocusedBorderColor = c.line.copy(alpha = 0.75f),
        disabledBorderColor = c.line.copy(alpha = 0.35f),
        errorBorderColor = c.bad,
        focusedTextColor = c.ink,
        unfocusedTextColor = c.ink,
        disabledTextColor = c.muted.copy(alpha = 0.6f),
        focusedLabelColor = c.lime,
        unfocusedLabelColor = c.muted,
        disabledLabelColor = c.muted.copy(alpha = 0.5f),
        focusedPlaceholderColor = c.muted,
        unfocusedPlaceholderColor = c.muted,
        focusedSupportingTextColor = c.muted,
        unfocusedSupportingTextColor = c.muted,
        errorSupportingTextColor = c.bad,
        cursorColor = c.lime,
        selectionColors = TextSelectionColors(
            handleColor = c.lime,
            backgroundColor = c.lime.copy(alpha = 0.4f)
        ),
    )
}

@Composable
fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    placeholder: String? = null,
    maxLines: Int = 5,
    isError: Boolean = false,
    supportingText: String? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            isError = isError,
            supportingText = supportingText?.let { { Text(it) } },
            trailingIcon = trailingIcon,
            singleLine = false,
            maxLines = maxLines,
            enabled = enabled,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = bentoFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .then(LocalEditorFocus.current?.target() ?: Modifier)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormDropdownField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    enabled: Boolean = true,
    placeholder: String? = null,
    supportingText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    defaultOption: String? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val menuScrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val visibleOptions = remember(value, options, editable) {
        if (editable) filterDropdownOptions(options, value) else options
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { newExpanded ->
            if (!enabled) return@ExposedDropdownMenuBox
            if (!editable && newExpanded) {
                keyboardController?.hide()
            }
            expanded = newExpanded && dropdownHasEntries(visibleOptions, defaultOption)
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                if (editable) {
                    onValueChange(it)
                    // Typing is the search: open the menu as soon as the text matches an option, so
                    // a name that is already filled in can be replaced without tapping the field
                    // again, and close it instead of showing an empty menu when nothing matches.
                    expanded = filterDropdownOptions(options, it).isNotEmpty()
                }
            },
            readOnly = !editable,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { if (placeholder != null) Text(placeholder) },
            supportingText = supportingText?.let { { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(18.dp),
            colors = bentoFieldColors(),
            modifier = Modifier
                .then(LocalEditorFocus.current?.target() ?: Modifier)
                .menuAnchor(
                    type = if (editable) ExposedDropdownMenuAnchorType.PrimaryEditable
                    else ExposedDropdownMenuAnchorType.PrimaryNotEditable
                )
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (!editable && focusState.isFocused) {
                        keyboardController?.hide()
                    }
                }
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.verticalScrollbar(menuScrollState),
            scrollState = menuScrollState,
            shape = RoundedCornerShape(18.dp),
            containerColor = Bento.colors.surface2
        ) {
            // A first entry, by its name, whose pick blanks the field, as the default of a preset field does.
            defaultOption?.let { name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onValueChange("")
                        expanded = false
                        focusManager.clearFocus()
                    }
                )
                HorizontalDivider()
            }
            visibleOptions.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                        focusManager.clearFocus()
                    }
                )
            }
        }
    }
}

/**
 * Options an editable dropdown offers for the text the user has typed.
 *
 * A blank query, or one that already equals an option, keeps every option so the menu still works
 * as a plain picker. Any other query keeps the options containing it anywhere, ignoring case, so a
 * partly remembered or mid-string fragment still finds its entry.
 */
internal fun filterDropdownOptions(options: List<String>, query: String): List<String> {
    val trimmed = query.trim()
    return if (trimmed.isEmpty() || trimmed in options) {
        options
    } else {
        options.filter { it.contains(trimmed, ignoreCase = true) }
    }
}

/**
 * PattNG: whether a dropdown's menu has anything to list, its default entry or an option [visibleOptions] keeps. A tap
 * opens no empty menu, as typing never does.
 */
internal fun dropdownHasEntries(visibleOptions: List<String>, defaultOption: String?): Boolean =
    defaultOption != null || visibleOptions.isNotEmpty()
