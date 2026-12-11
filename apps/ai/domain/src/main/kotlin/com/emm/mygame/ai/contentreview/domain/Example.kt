package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.ExampleId

data class Example(val id: ExampleId, val row: WorksheetRow, val commit: String, val label: Verdict)
