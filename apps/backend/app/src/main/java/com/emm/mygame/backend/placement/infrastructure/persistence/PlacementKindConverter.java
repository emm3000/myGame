package com.emm.mygame.backend.placement.infrastructure.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

@Converter
class PlacementKindConverter implements AttributeConverter<PlacementKind, String> {

  @Override
  public String convertToDatabaseColumn(PlacementKind kind) {
    return toLabel(kind);
  }

  @Override
  public PlacementKind convertToEntityAttribute(String label) {
    return PlacementKind.valueOf(label.toUpperCase(Locale.ROOT));
  }

  static String toLabel(PlacementKind kind) {
    return kind.name().toLowerCase(Locale.ROOT);
  }
}
