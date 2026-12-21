package com.emm.mygame.backend.account.application.signup;

import com.emm.mygame.backend.account.domain.SignedIn;
import com.emm.mygame.backend.account.domain.VerificationLink;

public record SignedUp(SignedIn signedIn, VerificationLink link) {}
