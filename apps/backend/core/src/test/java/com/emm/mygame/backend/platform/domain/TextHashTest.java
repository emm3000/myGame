package com.emm.mygame.backend.platform.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TextHashTest {

  private static final TextHash SEED = new TextHash(0x9e3779b9);

  @ParameterizedTest
  @CsvSource({"lesson-1-1, 2917ad87", "word-1, b02ef395", "café, 4fa81372"})
  void hashes_a_text_as_hono_does(String text, String honoHash) {
    assertThat(TextHash.of(text, SEED).toHex()).isEqualTo(honoHash);
  }

  @Test
  void hashes_a_character_outside_the_basic_plane_as_one_code_point() {
    assertThat(TextHash.of("a🙂b", SEED).toHex()).isEqualTo("65b164a3");
  }

  @Test
  void writes_a_small_hash_with_its_leading_zeros() {
    assertThat(TextHash.of("word-24", SEED).toHex()).isEqualTo("006afb2a");
  }

  @Test
  void orders_a_hash_with_its_high_bit_set_after_one_without_it() {
    TextHash highBitSet = TextHash.of("word-1", SEED);
    TextHash highBitClear = TextHash.of("lesson-1-1", SEED);

    assertThat(highBitSet).isGreaterThan(highBitClear);
  }
}
