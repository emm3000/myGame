package com.emm.mygame.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.runtime.serialization.NavKeySerializer
import com.emm.mygame.Destination
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

internal class SavedBackStackSerializer(private val start: NavKey) : KSerializer<NavBackStack<NavKey>> {

    private val stored: KSerializer<NavBackStack<NavKey>> = NavBackStackSerializer(NavKeySerializer())

    override val descriptor: SerialDescriptor = stored.descriptor

    override fun serialize(encoder: Encoder, value: NavBackStack<NavKey>): Unit = stored.serialize(encoder, value)

    override fun deserialize(decoder: Decoder): NavBackStack<NavKey> =
        try {
            stored.deserialize(decoder).withSettingsOverMe()
        } catch (expectedRemovedDestination: ClassNotFoundException) {
            NavBackStack(start)
        }
}

private fun NavBackStack<NavKey>.withSettingsOverMe(): NavBackStack<NavKey> = apply {
    if (getOrNull(1) == Destination.Settings) add(1, Destination.Me)
}
