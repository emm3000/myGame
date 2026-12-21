package com.emm.mygame.backend.learning.domain;

import com.emm.mygame.backend.learning.memory.domain.MemoryCard;

public record HeldCard(String wordId, MemoryCard card) {}
