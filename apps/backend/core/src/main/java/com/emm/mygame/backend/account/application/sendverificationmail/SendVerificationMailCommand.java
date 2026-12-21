package com.emm.mygame.backend.account.application.sendverificationmail;

import com.emm.mygame.backend.account.domain.VerificationLink;

public record SendVerificationMailCommand(VerificationLink link) {}
