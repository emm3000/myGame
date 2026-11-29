package com.emm.mygame.theme

import android.content.SharedPreferences
import androidx.core.content.edit
import com.emm.mygame.core.model.theme.ThemePick
import com.emm.mygame.core.model.theme.ThemeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ThemeStore(private val preferences: SharedPreferences) : ThemeSettings {

    private val _pick: MutableStateFlow<ThemePick> = MutableStateFlow(preferences.storedPick())

    override val pick: StateFlow<ThemePick> = _pick.asStateFlow()

    override fun choose(pick: ThemePick) {
        preferences.edit { putString(PICK, pick.name) }
        _pick.value = pick
    }
}

private const val PICK: String = "pick"

private fun SharedPreferences.storedPick(): ThemePick =
    ThemePick.entries.firstOrNull { pick: ThemePick -> pick.name == getString(PICK, null) } ?: ThemePick.System
