package com.emm.mygame

import com.emm.mygame.core.model.account.PlayerLanguageReader
import com.emm.mygame.core.model.account.SessionRepository
import com.emm.mygame.core.model.learning.LearningRepository
import com.emm.mygame.core.model.learning.SentenceFeedbackRepository
import com.emm.mygame.core.model.learning.call.CallRepository
import com.emm.mygame.core.model.learning.call.FinishedCalls
import com.emm.mygame.core.model.learning.lessons.LessonReadingRepository
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.texts.TextRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.placement.PlacementRepository
import com.emm.mygame.core.model.reminder.ReminderNotifications
import com.emm.mygame.core.model.reminder.StudyReminderChoice
import com.emm.mygame.core.model.reminder.StudyReminderSettings
import com.emm.mygame.core.model.theme.ThemePick
import com.emm.mygame.core.model.theme.ThemeSettings
import com.emm.mygame.core.model.voice.EarSupport
import com.emm.mygame.core.model.voice.PhoneEar
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.model.voice.RealCall
import com.emm.mygame.core.model.voice.TalkTakes
import com.emm.mygame.core.network.platform.SessionEnds
import com.emm.mygame.core.testing.FakeCallRepository
import com.emm.mygame.core.testing.FakeFinishedCalls
import com.emm.mygame.core.testing.FakeFinishedTalks
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakeLearnerWordsRepository
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakeLessonReadingRepository
import com.emm.mygame.core.testing.FakePhoneEar
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeRealCall
import com.emm.mygame.core.testing.FakePlacementRepository
import com.emm.mygame.core.testing.FakePlayerLanguageReader
import com.emm.mygame.core.testing.FakeReminderNotifications
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.FakeSessionRepository
import com.emm.mygame.core.testing.FakeStudyReminderSettings
import com.emm.mygame.core.testing.FakeTalkTakes
import com.emm.mygame.core.testing.FakeTextRepository
import com.emm.mygame.core.testing.FakeThemeSettings
import kotlin.time.Clock
import org.koin.core.module.Module
import org.koin.dsl.module

fun fakePortBindings(
    clock: Clock = Clock.System,
    sessionEnds: SessionEnds = SessionEnds(),
    languages: PlayerLanguageReader = FakePlayerLanguageReader(),
    sessions: SessionRepository = FakeSessionRepository(),
    texts: TextRepository = FakeTextRepository(),
    lessonReadings: LessonReadingRepository = FakeLessonReadingRepository(),
    learnerWords: LearnerWordsRepository = FakeLearnerWordsRepository(),
    learner: LearnerRepository = FakeLearnerRepository(),
    learning: LearningRepository = FakeLearningRepository(),
    sentenceFeedback: SentenceFeedbackRepository = FakeSentenceFeedbackRepository(),
    calls: CallRepository = FakeCallRepository(),
    finishedCalls: FinishedCalls = FakeFinishedCalls(),
    placements: PlacementRepository = FakePlacementRepository(),
    studyReminders: StudyReminderSettings = FakeStudyReminderSettings(StudyReminderChoice.firstChoice),
    reminderNotifications: ReminderNotifications = FakeReminderNotifications(areAllowed = true, canAsk = true),
    themes: ThemeSettings = FakeThemeSettings(ThemePick.System),
    voice: PhoneVoice = FakePhoneVoice(canSpeak = true),
    ear: PhoneEar = FakePhoneEar(EarSupport.HearsEnglish),
    recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true),
    talks: FinishedTalks = FakeFinishedTalks(),
    talkTakes: TalkTakes = FakeTalkTakes(recorder),
): Module = module {
    single<Clock> { clock }
    single { sessionEnds }
    single { languages }
    single { sessions }
    single { texts }
    single { lessonReadings }
    single { learnerWords }
    single { learner }
    single { learning }
    single { sentenceFeedback }
    single { calls }
    single { finishedCalls }
    single<RealCall> { FakeRealCall() }
    single { placements }
    single { studyReminders }
    single { reminderNotifications }
    single { themes }
    single { voice }
    single { ear }
    single<PhoneRecorder> { recorder }
    single { talks }
    single { talkTakes }
}
