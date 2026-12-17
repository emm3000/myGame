package com.emm.mygame

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import androidx.lifecycle.SavedStateHandle
import com.emm.mygame.core.model.account.EmailVerificationToken
import com.emm.mygame.core.model.account.PasswordResetToken
import com.emm.mygame.core.model.account.PlayerScaffold
import com.emm.mygame.core.model.learning.TextId
import com.emm.mygame.feature.account.password.ResetPasswordViewModel
import com.emm.mygame.feature.account.signin.SignInViewModel
import com.emm.mygame.feature.account.signup.SignUpViewModel
import com.emm.mygame.feature.account.verification.VerifyEmailViewModel
import com.emm.mygame.feature.learning.reviews.DealtReviews
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.wordlist.WordListViewModel
import com.emm.mygame.feature.learning.words.WordGroup
import com.emm.mygame.feature.lessons.text.LessonsTextViewModel
import com.emm.mygame.feature.lessons.words.LessonVisit
import com.emm.mygame.feature.lessons.words.LessonWordsViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.definition
import org.koin.test.verify.injectedParameters
import org.koin.test.verify.verify
import java.io.File
import kotlin.reflect.KClass

@OptIn(KoinExperimentalAPI::class)
class AppBindingsTest {

    @Test
    fun `every constructor parameter of a binding is bound or declared`() {
        appBindings.verify(
            extraTypes = unboundTypes,
            injections = injectedParameters(
                definition<SignInViewModel>(Boolean::class),
                definition<SignUpViewModel>(PlayerScaffold::class),
                definition<ResetPasswordViewModel>(PasswordResetToken::class),
                definition<VerifyEmailViewModel>(EmailVerificationToken::class),
                definition<LessonsTextViewModel>(TextId::class),
                definition<LessonWordsViewModel>(LessonVisit::class),
                definition<ReviewViewModel>(DealtReviews::class),
                definition<WordListViewModel>(WordGroup::class),
            ),
        )
    }
}

private val unboundTypes: List<KClass<*>> = listOf(
    Context::class,
    SavedStateHandle::class,
    File::class,
    Handler::class,
    SharedPreferences::class,
    CoroutineScope::class,
    CoroutineDispatcher::class,
    Function0::class,
    Function1::class,
    Function2::class,
)
