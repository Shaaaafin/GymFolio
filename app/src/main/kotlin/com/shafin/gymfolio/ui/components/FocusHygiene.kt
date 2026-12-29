package com.shafin.gymfolio.ui.components

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Automatically clears active text-field focus when the soft keyboard closes
 * so numeric boxes never keep a permanently blinking cursor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClearFocusOnImeHide() {
    val focusManager = LocalFocusManager.current
    val imeVisible = WindowInsets.isImeVisible
    var wasVisible by remember { mutableStateOf(false) }

    LaunchedEffect(imeVisible) {
        if (wasVisible && !imeVisible) {
            focusManager.clearFocus(force = true)
        }
        wasVisible = imeVisible
    }
}

/**
 * Clears active text-field focus as soon as the user begins scrolling a list.
 */
@Composable
fun ClearFocusOnScroll(listState: LazyListState) {
    val focusManager = LocalFocusManager.current
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }
}
