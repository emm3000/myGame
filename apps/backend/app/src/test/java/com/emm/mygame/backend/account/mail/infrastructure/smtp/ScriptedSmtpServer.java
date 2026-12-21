package com.emm.mygame.backend.account.mail.infrastructure.smtp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

final class ScriptedSmtpServer implements AutoCloseable {

  enum AnswerToQuit {
    SILENCE,
    RESET
  }

  private static final int LONGEST_WAIT_MILLISECONDS = 5000;

  private final ServerSocket listener;
  private final AnswerToQuit answerToQuit;

  ScriptedSmtpServer(AnswerToQuit answerToQuit) throws IOException {
    this.answerToQuit = answerToQuit;
    this.listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
    listener.setSoTimeout(LONGEST_WAIT_MILLISECONDS);
    Thread.ofVirtual().start(this::acceptOneMail);
  }

  String smtpUrl() {
    return "smtp://127.0.0.1:" + listener.getLocalPort();
  }

  @Override
  public void close() throws IOException {
    listener.close();
  }

  private void acceptOneMail() {
    try (Socket client = listener.accept()) {
      client.setSoTimeout(LONGEST_WAIT_MILLISECONDS);
      var lines =
          new BufferedReader(
              new InputStreamReader(client.getInputStream(), StandardCharsets.US_ASCII));
      answer(client, "220 ready");
      String line = lines.readLine();
      while (!line.equals("QUIT")) {
        if (line.equals("DATA")) {
          answer(client, "354 go on");
          skipTheMail(lines);
        }
        answer(client, "250 ok");
        line = lines.readLine();
      }
      switch (answerToQuit) {
        case SILENCE -> lines.readLine();
        case RESET -> client.setSoLinger(true, 0);
      }
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
  }

  private static void skipTheMail(BufferedReader lines) throws IOException {
    String line = lines.readLine();
    while (!line.equals(".")) {
      line = lines.readLine();
    }
  }

  private static void answer(Socket client, String reply) throws IOException {
    client.getOutputStream().write((reply + "\r\n").getBytes(StandardCharsets.US_ASCII));
  }
}
