package com.emm.mygame.backend.account.application.signin;

import com.emm.mygame.backend.account.application.checkpassword.CheckedCredentials;

public record SignInCommand(CheckedCredentials checked) {}
