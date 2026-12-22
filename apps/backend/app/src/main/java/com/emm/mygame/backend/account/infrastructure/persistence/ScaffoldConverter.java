package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

@Converter
class ScaffoldConverter implements AttributeConverter<Scaffold, String> {

  @Override
  public String convertToDatabaseColumn(Scaffold scaffold) {
    return toLabel(scaffold);
  }

  @Override
  public Scaffold convertToEntityAttribute(String label) {
    return Scaffold.valueOf(label.toUpperCase(Locale.ROOT));
  }

  static String toLabel(Scaffold scaffold) {
    return scaffold.name().toLowerCase(Locale.ROOT);
  }
}
