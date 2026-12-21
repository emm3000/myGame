package com.emm.mygame.backend.learning.infrastructure.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

@Converter
class CardStateConverter implements AttributeConverter<CardState, String> {

  @Override
  public String convertToDatabaseColumn(CardState state) {
    return state.name().toLowerCase(Locale.ROOT);
  }

  @Override
  public CardState convertToEntityAttribute(String label) {
    return CardState.valueOf(label.toUpperCase(Locale.ROOT));
  }
}
