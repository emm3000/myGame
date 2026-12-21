package com.emm.mygame.backend.placement.domain;

public sealed interface Placement permits SkippedPlacement, TakenPlacement {}
