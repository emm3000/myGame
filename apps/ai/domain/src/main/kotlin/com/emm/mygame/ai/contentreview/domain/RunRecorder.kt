package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Recorder
import com.emm.mygame.ai.run.domain.RunHeader

interface RunRecorder : Recorder<RunHeader, RunEntry>
