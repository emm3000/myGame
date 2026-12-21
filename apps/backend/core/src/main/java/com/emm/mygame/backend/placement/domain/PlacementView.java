package com.emm.mygame.backend.placement.domain;

public sealed interface PlacementView permits OfferedPlacement, AskingPlacement, ClosedPlacement {}
