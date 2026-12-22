package com.emm.mygame.backend.platform.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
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

  @ParameterizedTest
  @CsvSource({
    "lesson-1-1, 1970-01-01T00:00:00Z, 017a7bd6",
    "lesson-1-1, 1970-01-01T00:00:00.001Z, 4b5184d2",
    "word-1, 1970-02-19T17:02:47.295Z, a6d38b82",
    "word-1, 1970-02-19T17:02:47.296Z, 96c0ff39",
    "word-1, 1970-01-25T20:31:23.648Z, b2efb14d",
    "lesson-1-1, 1969-12-31T23:59:59.999Z, 6a0f07f3",
    "café, 1901-05-04T03:02:01.007Z, 9be26e97",
    "a🙂b, 2026-12-21T09:15:30.123Z, 8ad8dba3",
    "lesson-12-7, 2026-11-10T09:00:00Z, a56f4e6d",
    "'', 2026-12-21T09:15:30.123Z, 897f7e41"
  })
  void hashes_a_text_under_an_instant_as_hono_does(String text, Instant key, String honoHash) {
    assertThat(TextHash.of(text, key).toHex()).isEqualTo(honoHash);
  }
}
