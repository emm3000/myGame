package com.emm.mygame.backend.account.application.signup;

import com.emm.mygame.backend.account.domain.EmailAddress;
import com.emm.mygame.backend.account.domain.NewPassword;
import com.emm.mygame.backend.learning.scaffold.domain.Scaffold;

public record SignUpCommand(EmailAddress email, NewPassword password, Scaffold scaffold) {}
