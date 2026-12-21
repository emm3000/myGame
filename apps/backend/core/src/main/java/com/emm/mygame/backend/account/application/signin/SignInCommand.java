package com.emm.mygame.backend.account.application.signin;

import com.emm.mygame.backend.account.domain.PlayerCredentials;

public record SignInCommand(PlayerCredentials checkedCredentials) {}
