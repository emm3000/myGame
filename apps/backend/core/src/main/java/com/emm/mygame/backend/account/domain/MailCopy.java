package com.emm.mygame.backend.account.domain;

import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public interface MailCopy {

  MailWording verificationMail(Scaffold scaffold, String link);
}
