package com.emm.mygame.feature.learning.wordlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerRepository
import com.emm.mygame.core.model.learning.reads.ReadAnswer
import com.emm.mygame.core.model.learning.reads.readUntilReached
import com.emm.mygame.core.model.learning.words.LearnerWords
import com.emm.mygame.core.model.learning.words.LearnerWordsRepository
import com.emm.mygame.core.model.learning.words.LearnerWordsResult
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import com.emm.mygame.core.ui.frameText
import com.emm.mygame.feature.learning.words.WordGroup
import com.emm.mygame.feature.learning.words.keepWordsCurrent
import com.emm.mygame.feature.learning.words.wordsIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.time.Clock

class WordListViewModel(
    private val group: WordGroup,
    private val words: LearnerWordsRepository,
    private val learner: LearnerRepository,
    private val voice: PhoneVoice,
    private val clock: Clock,
) : ViewModel() {

    private val _state: MutableStateFlow<WordListUiState> = MutableStateFlow(WordListUiState.Loading)
    val state: StateFlow<WordListUiState> = _state.asStateFlow()

    private var reading: Job? = null

    private var said: PhoneSound? = null

    private var sounding: WordId? = null

    private val listen: WordListUiState.Listen
        get() = WordListUiState.Listen(
            canListen = voice.canSpeak.value,
            sounding = sounding.takeIf { voice.isSounding.value },
        )

    init {
        viewModelScope.launch { combine(voice.canSpeak, voice.isSounding) { _, _ -> }.collect { redraw() } }
    }

    fun onIntent(intent: WordListIntent) {
        when (intent) {
            WordListIntent.ScreenShown -> read()
            WordListIntent.ScreenHidden -> hide()
            WordListIntent.RetryTapped -> retry()
            is WordListIntent.ListenTapped -> listenTo(intent.word)
        }
    }

    private fun retry() {
        if (_state.value != WordListUiState.Failed) return
        _state.value = WordListUiState.Loading
        read()
    }

    private fun read() {
        reading?.cancel()
        reading = viewModelScope.launch { keepWordsCurrent(learner.learner, clock, ::readShown) }
    }

    private suspend fun readShown() {
        val read: LearnerWords = readUntilReached(::readWords, onUnreachable = ::fail) ?: return
        if (read.wordsIn(group).none { word: LearnerWords.Word -> word.id == sounding }) silence()
        _state.value = read.listOf(group, listen)
    }

    private fun fail() {
        silence()
        _state.value = WordListUiState.Failed
    }

    private fun hide() {
        reading?.cancel()
        silence()
        _state.value = WordListUiState.Loading
    }

    private fun listenTo(word: WordId) {
        val sentence: String = sentenceOf(word) ?: return
        val wasSaying: Boolean = voice.isSounding.value && sounding == word
        if (voice.isSounding.value) voice.stop()
        if (wasSaying) return
        sounding = word
        said = voice.say(listOf(sentence))
        redraw()
    }

    private fun sentenceOf(word: WordId): String? {
        val content: WordListUiState.Content = _state.value as? WordListUiState.Content ?: return null
        val listed: WordListUiState.ListedWord =
            content.words.firstOrNull { shown: WordListUiState.ListedWord -> shown.id == word } ?: return null
        return listed.sentence.map(KeepGoingSpan::span).frameText()
    }

    private fun silence() {
        said?.stopIfLatest()
        said = null
        sounding = null
    }

    private fun redraw() {
        val content: WordListUiState.Content = _state.value as? WordListUiState.Content ?: return
        _state.value = content.copy(listen = listen)
    }

    private suspend fun readWords(): ReadAnswer<LearnerWords> =
        when (val answer: LearnerWordsResult = words.readWords()) {
            is LearnerWordsResult.Read -> ReadAnswer.Read(answer.words)
            LearnerWordsResult.Unreachable -> ReadAnswer.Unreachable
        }
}
