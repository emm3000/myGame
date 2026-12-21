package com.emm.mygame.backend.account.application.resendverificationmail;

import com.emm.mygame.backend.account.domain.PlayerId;

public record ResendVerificationMailCommand(PlayerId playerId) {}
