package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.Recorder
import com.emm.mygame.ai.run.domain.RunHeader

interface FeedbackRecorder : Recorder<RunHeader, FeedbackEntry>
