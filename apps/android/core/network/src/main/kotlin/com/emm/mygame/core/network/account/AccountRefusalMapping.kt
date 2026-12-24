package com.emm.mygame.core.network.account

import com.emm.mygame.core.model.account.PasswordResetResult
import com.emm.mygame.core.model.account.SignInRefusal
import com.emm.mygame.core.model.account.SignUpRefusal
import com.emm.mygame.core.network.generated.models.BareApiError

internal fun BareApiError.Kind?.toSignInRefusal(): SignInRefusal =
    if (this == BareApiError.Kind.InvalidCredentials) SignInRefusal.InvalidCredentials else SignInRefusal.Unrecognized

internal fun BareApiError.Kind?.toSignUpRefusal(): SignUpRefusal = when (this) {
    BareApiError.Kind.WeakPassword -> SignUpRefusal.WeakPassword
    BareApiError.Kind.EmailTaken -> SignUpRefusal.EmailTaken
    BareApiError.Kind.MalformedEmail -> SignUpRefusal.MalformedEmail
    else -> SignUpRefusal.Unrecognized
}

internal fun BareApiError.Kind?.toPasswordResetRefusal(): PasswordResetResult = when (this) {
    BareApiError.Kind.TokenInvalid -> PasswordResetResult.LinkRefused
    BareApiError.Kind.WeakPassword -> PasswordResetResult.WeakPassword
    else -> PasswordResetResult.Unreachable
}
