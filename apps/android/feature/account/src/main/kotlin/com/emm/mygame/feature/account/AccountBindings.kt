package com.emm.mygame.feature.account

import com.emm.mygame.core.model.account.EmailVerificationToken
import com.emm.mygame.core.model.account.PasswordResetToken
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.feature.account.password.ForgotPasswordViewModel
import com.emm.mygame.feature.account.password.ResetPasswordViewModel
import com.emm.mygame.feature.account.settings.EmailNoticeViewModel
import com.emm.mygame.feature.account.settings.SettingsViewModel
import com.emm.mygame.feature.account.settings.TalkCountViewModel
import com.emm.mygame.feature.account.settings.ThemeChoiceViewModel
import com.emm.mygame.feature.account.signin.SignInViewModel
import com.emm.mygame.feature.account.signup.SignUpViewModel
import com.emm.mygame.feature.account.verification.VerifyEmailViewModel
import java.time.ZoneId
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val accountBindings: Module
    get() = module {
        viewModel { (isSessionEnded: Boolean) ->
            SignInViewModel(sessions = get(), recorder = get(), isSessionEnded = isSessionEnded)
        }
        viewModel { (phoneScaffold: PlayerScaffold) ->
            SignUpViewModel(sessions = get(), savedState = get(), phoneScaffold = phoneScaffold)
        }
        viewModelOf(::ForgotPasswordViewModel)
        viewModel { (token: PasswordResetToken?) ->
            ResetPasswordViewModel(sessions = get(), recorder = get(), token = token)
        }
        viewModel { (token: EmailVerificationToken?) ->
            VerifyEmailViewModel(sessions = get(), savedState = get(), token = token)
        }
        viewModelOf(::SettingsViewModel)
        viewModelOf(::EmailNoticeViewModel)
        viewModelOf(::ThemeChoiceViewModel)
        viewModel { TalkCountViewModel(talks = get(), zone = ZoneId::systemDefault) }
    }
