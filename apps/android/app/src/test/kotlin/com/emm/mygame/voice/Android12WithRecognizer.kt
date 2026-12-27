package com.emm.mygame.voice

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Resources

internal class Android12WithRecognizer(base: Context) : ContextWrapper(base) {

    override fun getResources(): Resources = RecognizerResources(super.getResources())
}

// Robolectric fakes the on-device recognizer's presence from API 33 alone, and Resources has no other constructor
@Suppress("DEPRECATION")
private class RecognizerResources(base: Resources) : Resources(base.assets, base.displayMetrics, base.configuration) {

    override fun getText(id: Int): CharSequence =
        if (id == recognizerId) "com.example/.OnDeviceRecognizer" else super.getText(id)
}

private val recognizerId: Int =
    Resources.getSystem().getIdentifier("config_defaultOnDeviceSpeechRecognitionService", "string", "android")
