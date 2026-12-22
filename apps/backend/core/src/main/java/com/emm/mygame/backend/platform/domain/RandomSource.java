package com.emm.mygame.backend.platform.domain;

import java.util.List;

public interface RandomSource {

  <T> List<T> sample(List<T> items, int count);
}
