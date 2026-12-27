package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.Recorder
import com.emm.mygame.ai.run.domain.RunHeader

interface CallRecorder : Recorder<RunHeader, CallEntry>
