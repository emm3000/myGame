package com.emm.mygame.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

@Composable
internal fun rememberBackStack(start: NavKey): NavBackStack<NavKey> =
    rememberSerializable(serializer = SavedBackStackSerializer(start)) { NavBackStack(start) }
