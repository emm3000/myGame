package com.emm.mygame.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity

private const val LARGE_TYPE_SCALE: Float = 1.5f

@Composable
@ReadOnlyComposable
internal fun isLargeType(): Boolean = LocalDensity.current.fontScale >= LARGE_TYPE_SCALE
