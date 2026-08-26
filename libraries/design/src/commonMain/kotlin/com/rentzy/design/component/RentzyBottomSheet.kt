package com.rentzy.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * App-standard modal bottom sheet: a [ModalBottomSheet] whose content Column bakes in
 * [dismissKeyboardOnTap] so tapping empty space inside the sheet always closes the keyboard —
 * essential for the numeric/phone keypads that have no "Done"/return key. Route every sheet
 * through here (rather than [ModalBottomSheet] directly) so keyboard dismissal is guaranteed
 * everywhere, not re-derived per sheet.
 *
 * Callers style the content via [modifier] (their own padding / window insets) and
 * [verticalArrangement]; the sheet defaults to fully expanded so pinned buttons aren't clipped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentzyBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Fully expanded (no half-height state) so pinned buttons at the bottom are never clipped.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().dismissKeyboardOnTap().then(modifier),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}
