package com.emm.mygame.core.designsystem.control

import com.emm.mygame.core.designsystem.text.MyGameLabel

class MyGameSegment(val label: MyGameLabel, val isChosen: Boolean, val onClick: () -> Unit)
