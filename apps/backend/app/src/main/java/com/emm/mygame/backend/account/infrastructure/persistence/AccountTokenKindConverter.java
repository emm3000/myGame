package com.emm.mygame.backend.account.infrastructure.persistence;

import com.emm.mygame.backend.account.domain.AccountTokenKind;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

@Converter
class AccountTokenKindConverter implements AttributeConverter<AccountTokenKind, String> {

  @Override
  public String convertToDatabaseColumn(AccountTokenKind kind) {
    return kind.name().toLowerCase(Locale.ROOT);
  }

  @Override
  public AccountTokenKind convertToEntityAttribute(String label) {
    return AccountTokenKind.valueOf(label.toUpperCase(Locale.ROOT));
  }
}
