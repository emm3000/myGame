package com.emm.mygame.feature.learning.wordlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import com.emm.mygame.core.designsystem.frame.MyGameCard
import com.emm.mygame.core.designsystem.frame.MyGameHairline
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.text.englishTextOf
import com.emm.mygame.core.designsystem.text.spokenText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.keptCountLineOf
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.core.ui.toMyGameSupport
import com.emm.mygame.core.ui.voice.ListenButton
import com.emm.mygame.feature.learning.R
import com.emm.mygame.feature.learning.words.markedSentenceOf

@Composable
internal fun ListedWords(
    content: WordListUiState.Content,
    onIntent: (WordListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        when {
            content.words.isNotEmpty() -> WordRows(content = content, onIntent = onIntent)
            content.keptCount > 0 -> NoWordLine(text = allKeptLineOf(content.keptCount))
            else -> NoWordLine(text = fixedCopyResource(R.string.word_list_empty))
        }
    }
}

@Composable
private fun WordRows(content: WordListUiState.Content, onIntent: (WordListIntent) -> Unit) {
    MyGameCard {
        content.words.forEachIndexed { index: Int, listed: WordListUiState.ListedWord ->
            if (index > 0) MyGameHairline()
            WordRow(listed = listed, listen = content.listen, onIntent = onIntent)
        }
    }
    if (content.keptCount > 0) {
        MyGameText(
            label = rememberPlayerCopy().keptCountLineOf(content.keptCount),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.inkMuted,
        )
    }
}

@Composable
private fun WordRow(
    listed: WordListUiState.ListedWord,
    listen: WordListUiState.Listen,
    onIntent: (WordListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = MyGameSpacing.step3),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step1),
            modifier = Modifier.semantics(mergeDescendants = true) {},
        ) {
            MyGameText(
                text = englishTextOf(listed.word),
                style = MyGameTypography.title,
                color = MyGameTheme.colors.ink,
            )
            MyGameText(text = listed.meaningText(), style = MyGameTypography.body, color = MyGameTheme.colors.inkMuted)
            MyGameText(
                text = markedSentenceOf(listed.sentence),
                style = MyGameTypography.reading,
                color = MyGameTheme.colors.ink,
            )
        }
        ListenButton(
            canListen = listen.canListen,
            isSounding = listen.sounding == listed.id,
            busyDescription = chromeResource(R.string.review_waiting),
            onListen = { onIntent(WordListIntent.ListenTapped(listed.id)) },
        )
    }
}

@Composable
private fun NoWordLine(text: String, modifier: Modifier = Modifier) {
    MyGameText(text = text, style = MyGameTypography.body, color = MyGameTheme.colors.inkMuted, modifier = modifier)
}

@Composable
private fun allKeptLineOf(keptCount: Int): String = fixedCopyResource(R.string.word_list_all_kept, "count" to keptCount)

private fun WordListUiState.ListedWord.meaningText(): AnnotatedString =
    WordSupport(shown = WordSupport.Shown.Beside, text = meaning.text, language = meaning.language)
        .toMyGameSupport()
        .spokenText()
