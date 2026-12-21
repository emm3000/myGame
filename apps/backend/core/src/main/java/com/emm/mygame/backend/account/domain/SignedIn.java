package com.emm.mygame.backend.account.domain;

import java.time.Instant;

public record SignedIn(Player player, Token token, Instant expiresAt) {}
