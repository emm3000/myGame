package com.emm.mygame.backend.account.mail.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public interface MailCopy {

  MailWording verificationMail(Scaffold scaffold, String link);

  MailWording resetMail(Scaffold scaffold, String link);
}
