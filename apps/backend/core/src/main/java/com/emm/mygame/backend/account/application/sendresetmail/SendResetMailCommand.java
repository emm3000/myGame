package com.emm.mygame.backend.account.application.sendresetmail;

import com.emm.mygame.backend.account.domain.ResetLink;

public record SendResetMailCommand(ResetLink link) {}
