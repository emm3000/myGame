package com.emm.mygame.ai

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.boot.SpringApplication
import org.springframework.boot.WebApplicationType
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.context.annotation.AnnotationConfigApplicationContext

class AiApplicationTest {
    @Test
    fun `run, draft and judge start no web server`() {
        val application: SpringApplication = aiApplication()

        assertEquals(WebApplicationType.NONE, application.webApplicationType)
        application.run().use { context: ConfigurableApplicationContext ->
            assertEquals(AnnotationConfigApplicationContext::class, context::class)
        }
    }
}
