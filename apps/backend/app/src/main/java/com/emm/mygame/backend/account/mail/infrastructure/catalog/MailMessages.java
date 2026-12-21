package com.emm.mygame.backend.account.mail.infrastructure.catalog;

final class MailMessages {

  private MailMessages() {}

  static final class En {

    private En() {}

    static String mailResetSubject() {
      return "Change your password";
    }

    static String mailResetText(String link) {
      return "Someone asked to change your Townword password. If it was you, open this link and choose a new one:\n\n" + link + "\n\nThe link works for one hour and only once.\n\nIf you did not ask for this, ignore this email: your password stays the same.";
    }

    static String mailVerificationSubject() {
      return "Confirm your email";
    }

    static String mailVerificationText(String link) {
      return "Open this link to confirm this email for your Townword account:\n\n" + link + "\n\nThe link works for 24 hours and only once. If it expires, ask for another one from the app.\n\nIf you did not create an account, ignore this email.";
    }
  }

  static final class Es {

    private Es() {}

    static String mailResetSubject() {
      return "Cambia tu contraseña";
    }

    static String mailResetText(String link) {
      return "Alguien ha pedido cambiar tu contraseña de Townword. Si fuiste tú, abre este enlace y elige una nueva:\n\n" + link + "\n\nEl enlace vale una hora y una sola vez.\n\nSi no pediste nada, ignora este correo: tu contraseña sigue siendo la misma.";
    }

    static String mailVerificationSubject() {
      return "Confirma tu correo";
    }

    static String mailVerificationText(String link) {
      return "Confirma que este correo es el de tu cuenta de Townword abriendo este enlace:\n\n" + link + "\n\nEl enlace vale 24 horas y una sola vez. Si caduca, pide otro desde la aplicación.\n\nSi no has creado ninguna cuenta, ignora este correo.";
    }
  }
}
