package com.emm.mygame.feature.account

import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.feature.account.signin.SignInViewModel
import com.emm.mygame.feature.account.signup.SignUpViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val accountBindings: Module
    get() = module {
        viewModel { (isSessionEnded: Boolean) ->
            SignInViewModel(sessions = get(), isSessionEnded = isSessionEnded)
        }
        viewModel { (phoneScaffold: PlayerScaffold) ->
            SignUpViewModel(sessions = get(), savedState = get(), phoneScaffold = phoneScaffold)
        }
    }
