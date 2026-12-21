package com.emm.mygame.backend.account.mail.infrastructure.catalog;

import com.emm.mygame.backend.account.mail.domain.MailCopy;
import com.emm.mygame.backend.account.mail.domain.MailWording;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.springframework.stereotype.Component;

@Component
class CatalogMailCopy implements MailCopy {

  @Override
  public MailWording verificationMail(Scaffold scaffold, String link) {
    return switch (scaffold) {
      case NONE ->
          new MailWording(
              MailMessages.En.mailVerificationSubject(),
              MailMessages.En.mailVerificationText(link));
      case ES ->
          new MailWording(
              MailMessages.Es.mailVerificationSubject(),
              MailMessages.Es.mailVerificationText(link));
    };
  }
}
