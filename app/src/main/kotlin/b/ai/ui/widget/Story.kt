/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 07:35:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Story mode renderer for ```story fenced blocks.
 *
 * The block is drawn as a paper card: scene headings become small uppercase rules,
 * dialogue becomes speaker chip + bubble, stage directions are muted italic, narration
 * is plain body text. Every line type is produced by [StoryParse], so this file only
 * does layout and never re-parses text.
 *
 * Export shares the common [DiagramBar]: a snapshot of the card plus two copy buttons,
 * one for the original fence source and one for the plain article text.
 */

package b.ai.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.StoryInkMuted
import b.ai.ui.theme.StoryPaper
import b.ai.ui.theme.StorySpeaker
import b.ai.ui.theme.TextPrimary

/**
 * Render one ```story block.
 *
 * @param src raw fenced body
 * @param color body text colour inherited from the markdown context
 */
@Composable
internal fun StoryView(src: String, color: Color) {
    val lines = remember(src) { StoryParse.parse(src) }
    // Blank body: show the raw text instead of an empty card
    if (lines.isEmpty()) {
        DiagramFallback(src)
        return
    }
    val fs = Cfg.mdFont.sp
    val lh = (Cfg.mdFont * Cfg.mdLine / 100f).sp
    val layer: GraphicsLayer = rememberGraphicsLayer()
    Column(Modifier.fillMaxWidth()) {
        // snapshotLayer records every draw that happens after it in the modifier chain, so
        // the paper colour has to follow it. Keeping the fill inside the recorded node is
        // what makes the exported PNG a card rather than light text on transparency.
        Column(
            Modifier
                .fillMaxWidth()
                .snapshotLayer(layer)
                .background(StoryPaper, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            lines.forEach { line ->
                when (line) {
                    is StoryLine.Scene -> StoryHeading(line)
                    is StoryLine.Say -> StorySay(line, color, fs, lh)
                    is StoryLine.Aside -> Text(
                        line.text,
                        fontSize = (Cfg.mdFont * 0.92f).sp,
                        lineHeight = lh,
                        fontStyle = FontStyle.Italic,
                        color = StoryInkMuted
                    )
                    is StoryLine.Narration -> Text(
                        line.text,
                        fontSize = fs,
                        lineHeight = lh,
                        color = color
                    )
                    StoryLine.Break -> Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(StoryInkMuted.copy(alpha = 0.35f), RoundedCornerShape(1.dp))
                            .padding(top = 0.5.dp)
                    )
                }//when line
            }//forEach line
        }//story card body
        DiagramBar(
            kind = DiagramKind.Story,
            copies = listOf(
                CopyAction(stringResource(R.string.md_copy_code)) { src },
                // Article form drops every marker so a paste into a novel draft stays clean
                CopyAction(stringResource(R.string.md_copy_plain)) {
                    StoryParse.plain(lines)
                }
            ),
            snapshot = { DiagramExport.snapshot(layer) },
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
        )
    }//story card
}//StoryView

/** Scene heading: a small rule plus the title, level 2 gets a lighter weight. */
@Composable
private fun StoryHeading(line: StoryLine.Scene) {
    val big = line.level <= 1
    Column(Modifier.fillMaxWidth().padding(top = if (big) 4.dp else 2.dp)) {
        if (big) {
            Text(
                line.title,
                fontSize = (Cfg.mdFont * 1.12f).sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        } else {
            Text(line.title, fontSize = (Cfg.mdFont * 0.95f).sp, color = StoryInkMuted)
        }
    }
}//StoryHeading

/** One dialogue line: a narrow speaker column plus the spoken text. */
@Composable
private fun StorySay(
    line: StoryLine.Say,
    color: Color,
    fs: TextUnit,
    lh: TextUnit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            line.who,
            modifier = Modifier.width(64.dp),
            fontSize = (Cfg.mdFont * 0.92f).sp,
            fontWeight = FontWeight.SemiBold,
            color = StorySpeaker,
            maxLines = 2
        )
        Text(
            line.text,
            modifier = Modifier.weight(1f),
            fontSize = fs,
            lineHeight = lh,
            color = color
        )
    }
}//StorySay