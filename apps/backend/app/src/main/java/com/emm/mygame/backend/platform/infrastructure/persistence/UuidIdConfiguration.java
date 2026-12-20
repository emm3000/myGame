package com.emm.mygame.backend.platform.infrastructure.persistence;

import java.util.UUID;
import org.springframework.aot.hint.annotation.RegisterReflection;
import org.springframework.context.annotation.Configuration;

@Configuration
@RegisterReflection(classes = UUID[].class)
class UuidIdConfiguration {}
