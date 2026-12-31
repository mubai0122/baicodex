/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.list.diff

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.theme.DiffAddedInk
import b.ai.ui.theme.DiffAddedTint
import b.ai.ui.theme.DiffHairline
import b.ai.ui.theme.DiffRemovedInk
import b.ai.ui.theme.DiffRemovedTint
import b.ai.ui.theme.DiffSurface
import b.ai.ui.theme.DiffSurfaceWell
import b.ai.ui.theme.DiffWellHairline
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcPencil
import b.ai.ui.widget.base.IcTick

// Motion of the read only panel, mirrors the reference rewrite diff feel
internal const val RewritePanelDurationMs = 260

internal const val RewritePanelBounce = 0.09f

// The panel only carries a light corner, a deep radius read as a bubble rather than a list
internal const val RewritePanelRadius = 10

// Gap between the panel edge and the text well
internal const val RewritePanelPadding = 6

// The text well shrinks its corner by the padding so the outer surface reads as a frame around it
internal fun rewriteInnerRadius(radius: Int): Int = maxOf(4, radius - RewritePanelPadding)

// Body text of the diff sits at about sixty percent of the old size so the hunk reads as a listing
internal const val RewriteBodyFontSp = 8.5f

// Line box of the body, the airy pitch keeps the shrunken text readable while scanning
internal const val RewriteBodyLineSp = 20f

// Header, gutter and hunk head sizes
internal const val RewriteHeadFontSp = 9f

// The dialog title runs at half its old size so the panel reads as a listing, not as a header
internal const val RewriteTitleScale = 0.5f

// Motion of the inline drop down: the listing unfolds under its counter with an ease out curve
internal const val RewriteDropExpandMs = 260

internal const val RewriteDropFadeMs = 180

internal const val RewriteDropShrinkMs = 160

internal const val RewriteGutterFontSp = 8f

// The chip hugs the changed run, the capsule corner then wraps the glyphs without any slack
internal const val RewriteChipPadX = 2f

internal const val RewriteChipPadY = 0.5f

// Gap between two rows of the well
private val RewriteRowGap = 2.dp

// Width of one gutter number column for the widest line number of the hunk
internal fun rewriteGutterWidth(digits: Int): Int = (digits.coerceAtLeast(2) * 5 + 6)

// Read only rewrite style diff: the file and hunk head sit above a numbered listing, changed runs
// are tinted with a capsule chip that hugs the text. There is no accept or reject any more, the
// panel only shows what the tool changed. The inline form drops the shell and the title so the
// listing can be unfolded straight under the change counter, the dialog form shrinks the title
@Composable
internal fun RewriteDiff(
    lines: List<String>,
    modifier: Modifier = Modifier,
    scroll: Boolean = true,
    file: String? = null,
    inline: Boolean = false,
    titleScale: Float = RewriteTitleScale,
) {
    val pair = remember(lines) { diffPairFromLines(lines) }
    val segs = remember(pair) { rewriteSegments(pair.first, pair.second) }
    val changes = remember(segs) { rewriteChangedCount(segs) }
    val rows = remember(lines) { diffRows(lines) }
    val head = remember(lines) { diffHunkHeader(lines) }
    val digits = remember(rows) { diffRowDigits(rows) }
    val radius = RewritePanelRadius
    val inner = remember(radius) { rewriteInnerRadius(radius) }
    val lead = if (inline) 0.dp else 11.dp

    // The panel fades in with the reference spring so the review never pops in flat
    val enter by
        animateFloatAsState(
            targetValue = if (changes == 0) 0f else 1f,
            animationSpec = spring(dampingRatio = 1f - RewritePanelBounce),
            label = "rewrite-enter",
        )

    val outerShape = RoundedCornerShape(radius.dp)
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = enter }
            .then(
                // The inline form hangs under the change counter, so it keeps neither shell nor title
                if (inline) Modifier
                // The panel is opaque and sits flat, only a hairline separates it from the chat
                else
                    Modifier.background(DiffSurface, outerShape)
                        .border(1.dp, DiffHairline, outerShape)
                        .padding(RewritePanelPadding.dp),
            ),
    ) {
        if (!inline) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 32.dp).padding(start = lead, end = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Pending edits wear the quill, a clean hunk wears the tick like the reference header
                if (changes == 0) {
                    IcTick(TextPrimary, side = 18.dp, stroke = 1.85.dp)
                } else {
                    IcPencil(TextPrimary, side = 18.dp, stroke = 1.85.dp)
                }
                Spacer(Modifier.width(7.dp))
                Text(
                    stringResource(R.string.cs_diff_title),
                    fontSize = (14f * titleScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.28).sp,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                // The counter sits on the right edge with tabular digits, one slot per change
                Text(
                    stringResource(R.string.cs_diff_count, changes),
                    fontSize = (12f * titleScale).sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
        }

        // The touched file and the original hunk head of the unified writer stay visible, so the
        // listing below still knows which file and which range of lines it belongs to
        if (!file.isNullOrBlank()) {
            Text(
                file,
                fontSize = RewriteHeadFontSp.sp,
                fontFamily = FontFamily.Monospace,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
                modifier = Modifier.fillMaxWidth().padding(start = lead, end = 6.dp, bottom = 2.dp),
            )
        }
        if (head != null) {
            Text(
                head,
                fontSize = RewriteHeadFontSp.sp,
                fontFamily = FontFamily.Monospace,
                color = TextSecondary.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(start = lead, end = 6.dp, bottom = 6.dp),
            )
        }

        if (changes == 0) {
            Text(
                stringResource(R.string.cs_diff_same),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier = Modifier.padding(start = lead, bottom = 4.dp),
            )
            return@Column
        }

        val wellShape = RoundedCornerShape(inner.dp)
        Box(
            Modifier.fillMaxWidth()
                .then(
                    // The inline form sits directly on the chat surface, so the well carries no face
                    if (inline) Modifier
                    else
                        Modifier.background(DiffSurfaceWell, wellShape)
                            .border(1.dp, DiffWellHairline, wellShape)
                )
                .then(if (scroll) Modifier.verticalScroll(glassScrollState()) else Modifier)
                .padding(
                    horizontal = if (inline) 0.dp else 8.dp,
                    vertical = if (inline) 0.dp else 8.dp,
                ),
        ) {
            Column(Modifier.fillMaxWidth()) {
                rows.forEach { row -> DiffRowView(row, digits) }
            }
        }
    }
}

// One numbered row of the listing, the gutter carries the old and the new line number
@Composable
private fun DiffRowView(row: DiffRow, digits: Int) {
    val body = remember(row) { rewriteRowText(row) }
    val ranges = remember(row) { rewriteRunRanges(row.runs) }
    // Layout of the row, the draw pass reads it to place the capsule chips under the glyphs
    val layout = remember { arrayOfNulls<TextLayoutResult>(1) }
    val gutterWidth = rewriteGutterWidth(digits).dp
    Row(Modifier.fillMaxWidth().padding(vertical = RewriteRowGap), verticalAlignment = Alignment.Top) {
        DiffGutter(row.oldNo, gutterWidth)
        DiffGutter(row.newNo, gutterWidth, trailing = 6.dp)
        Text(
            text = body,
            fontSize = RewriteBodyFontSp.sp,
            lineHeight = RewriteBodyLineSp.sp,
            letterSpacing = (-0.1).sp,
            color = if (row.elided) TextSecondary else TextPrimary,
            onTextLayout = { layout[0] = it },
            modifier =
                Modifier.fillMaxWidth().drawBehind {
                    // Rounded chip behind every changed run of this row, hugging the glyphs
                    val res = layout[0] ?: return@drawBehind
                    if (ranges.isEmpty()) return@drawBehind
                    val padX = RewriteChipPadX.dp.toPx()
                    val padY = RewriteChipPadY.dp.toPx()
                    val starts = (0 until res.lineCount).map { res.getLineStart(it) }
                    val ends = (0 until res.lineCount).map { res.getLineEnd(it, visibleEnd = true) }
                    for (range in ranges) {
                        val tint =
                            if (range.kind == RewriteRunKind.Removed) DiffRemovedTint
                            else DiffAddedTint
                        for (frag in rewriteRangeFragments(range, starts, ends)) {
                            val box = res.getPathForRange(frag.start, frag.end).getBounds()
                            if (box.isEmpty) continue
                            val h = box.height + padY * 2f
                            // A pill corner turns the tint into a capsule of the run height
                            drawRoundRect(
                                color = tint,
                                topLeft = Offset(box.left - padX, box.top - padY),
                                size = Size(box.width + padX * 2f, h),
                                cornerRadius = CornerRadius(h / 2f),
                            )
                        }
                    }
                },
        )
    }
}

// One line number column of a row, an absent side stays blank so both files keep their alignment
@Composable
private fun DiffGutter(number: Int?, width: androidx.compose.ui.unit.Dp, trailing: androidx.compose.ui.unit.Dp = 0.dp) {
    Text(
        text = number?.toString().orEmpty().padStart(2),
        fontSize = RewriteGutterFontSp.sp,
        fontFamily = FontFamily.Monospace,
        color = TextSecondary.copy(alpha = 0.5f),
        textAlign = TextAlign.End,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.width(width).padding(top = 1.dp, end = trailing),
    )
}

// Annotated paragraph of one row, the changed runs carry their ink and the removal its strike
private fun rewriteRowText(row: DiffRow): androidx.compose.ui.text.AnnotatedString =
    buildAnnotatedString {
        for (run in row.runs) {
            when (run.kind) {
                RewriteRunKind.Same -> append(run.text)
                RewriteRunKind.Removed ->
                    withStyle(
                        SpanStyle(
                            color = DiffRemovedInk,
                            textDecoration = TextDecoration.LineThrough,
                        )
                    ) {
                        append(run.text)
                    }
                RewriteRunKind.Inserted ->
                    withStyle(SpanStyle(color = DiffAddedInk)) {
                        append(run.text)
                    }
            }
        }
    }