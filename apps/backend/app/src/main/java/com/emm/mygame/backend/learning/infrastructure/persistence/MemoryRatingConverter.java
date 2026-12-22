package com.emm.mygame.backend.learning.infrastructure.persistence;

import com.emm.mygame.backend.learning.memory.domain.MemoryRating;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

@Converter
class MemoryRatingConverter implements AttributeConverter<MemoryRating, String> {

  @Override
  public @Nullable String convertToDatabaseColumn(@Nullable MemoryRating rating) {
    return rating == null ? null : rating.name().toLowerCase(Locale.ROOT);
  }

  @Override
  public @Nullable MemoryRating convertToEntityAttribute(@Nullable String label) {
    return label == null ? null : MemoryRating.valueOf(label.toUpperCase(Locale.ROOT));
  }
}
