package com.emm.mygame.backend.account.mail.infrastructure.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.emm.mygame.backend.account.mail.domain.MailWording;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;
import org.junit.jupiter.api.Test;

class CatalogMailCopyTest {

  private static final String LINK = "https://townword.example/verify-email?token=abc";

  private final CatalogMailCopy copy = new CatalogMailCopy();

  @Test
  void writes_the_verification_mail_in_english_for_a_player_without_a_scaffold() {
    MailWording wording = copy.verificationMail(Scaffold.NONE, LINK);

    assertThat(wording.subject()).isEqualTo("Confirm your email");
    assertThat(wording.text()).startsWith("Open this link").contains("\n\n" + LINK + "\n\n");
  }

  @Test
  void writes_the_verification_mail_in_spanish_for_a_player_on_the_spanish_scaffold() {
    MailWording wording = copy.verificationMail(Scaffold.ES, LINK);

    assertThat(wording.subject()).isEqualTo("Confirma tu correo");
    assertThat(wording.text()).startsWith("Confirma que").contains("\n\n" + LINK + "\n\n");
  }

  @Test
  void writes_the_reset_mail_in_english_for_a_player_without_a_scaffold() {
    MailWording wording = copy.resetMail(Scaffold.NONE, LINK);

    assertThat(wording.subject()).isEqualTo("Change your password");
    assertThat(wording.text()).startsWith("Someone asked").contains("\n\n" + LINK + "\n\n");
  }

  @Test
  void writes_the_reset_mail_in_spanish_for_a_player_on_the_spanish_scaffold() {
    MailWording wording = copy.resetMail(Scaffold.ES, LINK);

    assertThat(wording.subject()).isEqualTo("Cambia tu contraseña");
    assertThat(wording.text()).startsWith("Alguien ha pedido").contains("\n\n" + LINK + "\n\n");
  }
}
