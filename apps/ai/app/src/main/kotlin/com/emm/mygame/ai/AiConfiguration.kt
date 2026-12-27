package com.emm.mygame.ai

import com.emm.mygame.ai.call.infrastructure.CallConfiguration
import com.emm.mygame.ai.contentreview.infrastructure.ContentReviewConfiguration
import com.emm.mygame.ai.drafting.infrastructure.DraftingConfiguration
import com.emm.mygame.ai.platform.infrastructure.commandline.CommandLineConfiguration
import com.emm.mygame.ai.run.infrastructure.RunConfiguration
import com.emm.mygame.ai.sentencefeedback.infrastructure.SentenceFeedbackConfiguration
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Import

@Configuration(proxyBeanMethods = false)
@Import(
    RunConfiguration::class,
    ContentReviewConfiguration::class,
    DraftingConfiguration::class,
    SentenceFeedbackConfiguration::class,
    CallConfiguration::class,
    CommandLineConfiguration::class,
)
class AiConfiguration
