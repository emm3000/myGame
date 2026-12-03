package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.Verdict

internal val verdictsByName: Map<String, Verdict> = mapOf(
    "ok" to Verdict.Ok,
    "gap_fit" to Verdict.GapFit,
    "card_sense" to Verdict.CardSense,
    "unadmitted_structure" to Verdict.UnadmittedStructure,
    "anchor_frame_copy" to Verdict.AnchorFrameCopy,
    "not_speech" to Verdict.NotSpeech,
)

internal val namesByVerdict: Map<Verdict, String> =
    verdictsByName.entries.associate { (name: String, verdict: Verdict) -> verdict to name }
