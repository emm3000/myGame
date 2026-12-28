package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.RealCall

class FakeRealCall : RealCall {

    override var isGoingOn: Boolean = false
}
