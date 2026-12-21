package com.emm.mygame.backend.account.infrastructure.events;

import com.emm.mygame.backend.account.application.sendverificationmail.SendVerificationMail;
import com.emm.mygame.backend.account.application.sendverificationmail.SendVerificationMailCommand;
import com.emm.mygame.backend.account.domain.PlayerSignedUp;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class PlayerSignedUpListener {

  private final SendVerificationMail sendVerificationMail;

  PlayerSignedUpListener(SendVerificationMail sendVerificationMail) {
    this.sendVerificationMail = sendVerificationMail;
  }

  @TransactionalEventListener
  void mailTheLink(PlayerSignedUp event) {
    sendVerificationMail.execute(
        new SendVerificationMailCommand(event.email(), event.scaffold(), event.verifyToken()));
  }
}
