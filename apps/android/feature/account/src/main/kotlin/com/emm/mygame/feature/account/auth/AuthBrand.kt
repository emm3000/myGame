package com.emm.mygame.feature.account.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.feature.account.R

@Composable
internal fun AuthBrand(modifier: Modifier = Modifier) {
    MyGameText(
        text = stringResource(R.string.sign_in_brand),
        style = MyGameTypography.title,
        color = MyGameTheme.colors.action,
        modifier = modifier,
    )
}
