package com.tom7.gene.ui.common

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.tom7.gene.R

/** Brain glyph for chat memories chrome — matches the bubbly top-down reference mark. */
@Composable
fun GeneBrainGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painterResource(R.drawable.ic_brain),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(GrokChromeIconSize)
    )
}
