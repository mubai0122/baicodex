/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.base

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.media.img.Avatar
import b.ai.net.api.llm.text
import b.ai.ui.glass.panel.GhostBtnRadius
import b.ai.ui.glass.fx.LiquidCard
import b.ai.ui.glass.fx.LocalCardBackdrop
import b.ai.ui.glass.panel.LocalPanelBackdrop
import b.ai.ui.glass.panel.btnGlass
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.cardFace
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults

fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun Modifier.pressFx(src: InteractionSource, down: Float = 0.96f): Modifier {
    val pressed by src.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (pressed) down else 1f,
            animationSpec = spring(dampingRatio = 0.42f, stiffness = 900f),
            label = "pressFx",
        )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Modifier.longPress(onLong: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    combinedClickable(
        interactionSource = src,
        indication = null,
        onClick = {},
        onLongClick = onLong,
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Modifier.tapLong(onClick: () -> Unit, onLong: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    combinedClickable(
        interactionSource = src,
        indication = null,
        onClick = onClick,
        onLongClick = onLong,
    )
}

@Composable
fun CardBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    // A page level panel backdrop wins so plain pages keep the solid card face
    val panel = LocalPanelBackdrop.current
    if (panel != null) {
        val corner = Cfg.cardCorner.coerceIn(0, 32).dp
        Column(
            modifier = modifier.fillMaxWidth().panelGlass(panel, corner).padding(16.dp),
            content = content,
        )
        return
    }
    val backdrop = LocalCardBackdrop.current

    val latest by rememberUpdatedState(content)
    val body = remember { movableContentOf<ColumnScope> { scope -> latest.invoke(scope) } }

    val corner = Cfg.cardCorner.coerceIn(0, 32).dp
    if (Cfg.glassCard && backdrop != null) {
        LiquidCard(backdrop, modifier.fillMaxWidth(), corner = corner) { body(this) }
        return
    }
    val shape = RoundedCornerShape(corner)

    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = corner,
        insideMargin = androidx.compose.foundation.layout.PaddingValues(16.dp),
        colors = CardDefaults.defaultColors(color = cardFace(SurfaceWhite)),
    ) {
        body(this)
    }
}

/** Section heading, the optional icon is drawn in front of the text so the prefix switch can add it */
@Composable
fun SectionTitle(text: String, sub: String? = null, icon: ImageVector? = null) {
    Column(Modifier.padding(top = 18.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = AccentBlue,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                fontSize = 17.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp,
            )
        }
        if (sub != null) {
            Spacer(Modifier.height(2.dp))
            Text(sub, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = src,
        modifier = modifier.height(46.dp).pressFx(src),
        shape = RoundedCornerShape(12.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = AccentBlue,
                contentColor = OnAccent,
                disabledContainerColor = AccentBlue.copy(alpha = 0.35f),
                disabledContentColor = OnAccent,
            ),
    ) {
        Text(text, fontSize = 14.sp)
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Box(
        modifier
            .height(42.dp)
            .pressFx(src)
            // The shell follows the button glass switch, the flat face stays the default
            .btnGlass(GhostBtnRadius, veil = 0.22f)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 13.sp, color = TextPrimary)
    }
}

@Composable
fun CircleArrowButton(
    enabled: Boolean = true,
    size: Dp = 52.dp,
    desc: String = "",
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    Box(
        modifier =
            Modifier.size(size)
                .pressFx(src, down = 0.9f)
                .liquidBg(
                    CircleShape,
                    tint = if (enabled) AccentBlue else AccentBlue.copy(alpha = 0.35f),
                    always = true,
                )
                .clickable(
                    interactionSource = src,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        IcArrowRight(OnAccent, side = size * 0.42f, stroke = 2.2.dp)
    }
}

@Composable
fun Tag(text: String, fg: Color = AccentBlue, bg: Color = AccentBlueSoft) {
    Text(
        text = text,
        fontSize = 11.sp,
        color = fg,
        modifier =
            Modifier.background(bg, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun Field(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    secret: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = Int.MAX_VALUE,
) {
    Column(Modifier.padding(top = 10.dp)) {
        if (label.isNotBlank()) {
            Text(label, fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier =
                Modifier.fillMaxWidth()
                    .background(SurfaceMuted, RoundedCornerShape(12.dp))
                    .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 11.dp),
            textStyle = TextStyle(fontSize = 13.sp, color = TextPrimary),
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            cursorBrush = SolidColor(AccentBlue),
            visualTransformation =
                if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            decorationBox = { inner ->
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, fontSize = 13.sp, color = TextSecondary)
                }
                inner()
            },
        )
    }
}

@Composable
fun ChoiceRow(title: String, desc: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(vertical = 4.dp)
                .liquidBg(
                    RoundedCornerShape(12.dp),
                    tint = if (selected) AccentBlueSoft else SurfaceMuted,
                    gate = 0.dp,
                )
                .then(
                    if (selected) Modifier.border(1.dp, AccentBlue, RoundedCornerShape(12.dp))
                    else Modifier,
                )
                .tap { onClick() }
                .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
            if (desc != null) Text(desc, fontSize = 11.sp, color = TextSecondary)
        }
        if (selected) {
            Text("✓", fontSize = 14.sp, color = AccentBlue)
            Spacer(Modifier.size(2.dp))
        }
    }
}

@Composable
fun FieldBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(Modifier.padding(top = 10.dp)) {
        Text(label, fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .height(44.dp)
                    .background(SurfaceMuted, RoundedCornerShape(12.dp))
                    .border(1.dp, BorderGray, RoundedCornerShape(12.dp))
                    .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = 13.sp, color = TextSecondary, maxLines = 1)
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 13.sp, color = TextPrimary),
                    cursorBrush = SolidColor(AccentBlue),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(6.dp))
                trailing()
            }
        }
    }
}

@Composable
fun SquareIconBox(
    icon: ImageVector,
    desc: String = "",
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier.size(34.dp)
                .liquidBg(RoundedCornerShape(9.dp), tint = AccentBlueSoft)
                .tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = AccentBlue, modifier = Modifier.size(17.dp))
    }
}

@Composable
fun CircleIconBox(
    icon: ImageVector,
    desc: String = "",
    size: Dp = 30.dp,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier.size(size).liquidBg(CircleShape, tint = AccentBlueSoft).tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = AccentBlue,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun AvatarView(path: String, size: Dp, tint: Color = AccentBlue) {
    val bmp = remember(path) { Avatar.bitmap(path) }
    Box(
        Modifier.size(size).clip(CircleShape).background(AccentBlueSoft),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                Icons.Filled.Person,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.62f),
            )
        }
    }
}

@Composable
fun AvatarPick(title: String, desc: String, path: String, onPicked: (String) -> Unit) {
    val ctx = LocalContext.current
    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val saved = Avatar.importFrom(ctx, uri) ?: return@rememberLauncherForActivityResult
            onPicked(saved)
        }
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarView(path, 44.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, color = TextPrimary)
                Text(desc, fontSize = 10.sp, color = TextSecondary)
            }
            Text(
                stringResource(R.string.cm_pick_image),
                fontSize = 11.sp,
                color = AccentBlue,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft)
                        .tap { pick.launch("image/*") }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
            )
        }
        if (path.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.cm_clear_avatar),
                fontSize = 11.sp,
                color = DangerRed,
                modifier =
                    Modifier.background(DangerRedSoft, RoundedCornerShape(8.dp))
                        .tap { onPicked("") }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
            )
        }
    }
}