package com.emm.mygame.backend.learning.memory.domain;

import java.util.List;

record FsrsChain(String name, MemoryTerms terms, List<FsrsStep> steps) {}
