package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.ModelAnswer
import com.emm.mygame.ai.run.domain.ModelCall
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import java.time.Duration

internal class RunRequest<A : ModelAnswer, out E>(
    val call: ModelCall,
    val send: (ModelLimits) -> Outcome<A>,
    val entriesOf: (answer: Outcome<A>, latency: Duration) -> List<E>,
)
