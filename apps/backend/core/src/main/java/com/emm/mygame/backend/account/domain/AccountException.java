package com.emm.mygame.backend.account.domain;

public abstract sealed class AccountException extends RuntimeException
    permits EmailTakenException,
        InvalidCredentialsException,
        MailNotSentException,
        TokenInvalidException,
        WeakPasswordException {}
