package com.emm.mygame.backend.account.application.checkpassword;

import com.emm.mygame.backend.account.domain.InvalidCredentialsException;
import com.emm.mygame.backend.account.domain.PasswordHasher;
import com.emm.mygame.backend.account.domain.PlayerCredentials;
import com.emm.mygame.backend.account.domain.PlayerRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class CheckPassword {

  private final PlayerRepository players;
  private final PasswordHasher passwords;

  public CheckPassword(PlayerRepository players, PasswordHasher passwords) {
    this.players = players;
    this.passwords = passwords;
  }

  public CheckedCredentials execute(CheckPasswordCommand command) {
    Optional<PlayerCredentials> credentials = players.findCredentials(command.email());
    boolean isMatch =
        credentials
            .map(stored -> passwords.matches(stored.passwordHash(), command.password()))
            .orElseGet(() -> passwords.matchesDecoy(command.password()));
    if (!isMatch) {
      throw new InvalidCredentialsException();
    }
    return new CheckedCredentials(credentials.orElseThrow());
  }
}
