/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 09:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Render engine picker of the bundled model previewer.
 *
 * It is not a page of its own, it renders as the last section of the rendering and layout page.
 * The tier is stored in glb.json next to the other preview options and rides the page query
 * string. A tier whose native pipeline is not compiled into this build keeps the selection, the
 * section states that plain in words and the WebView pipeline keeps drawing while that stays
 * true. A pick is written silently, the section shows no saved hint.
 */

package b.ai.ui.screen.settings.kit.sec

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.device.model.GlbConf
import b.ai.device.model.GlbEngines
import b.ai.ui.theme.WarnAmber
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.set.seSecIconOn
import kotlinx.coroutines.delay

@Composable
internal fun M3drBody() {
    var cfg by remember { mutableStateOf(GlbConf.load()) }

    // A pick writes the file once, the short delay keeps a fast double tap off the disk path
    LaunchedEffect(cfg) {
        delay(240)
        GlbConf.save(cfg)
    }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(
            stringResource(R.string.m3dr_engine),
            stringResource(R.string.m3dr_engine_d),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.m3dr_engine),
        )
        SeCard {
            SelectField(
                stringResource(R.string.m3dr_engine),
                stringResource(GlbEngines.labelRes(cfg.engine)),
                GlbEngines.ALL,
                desc = stringResource(GlbEngines.descRes(cfg.engine)),
                optionLabel = { stringResource(it.labelRes) },
                isSelected = { cfg.engine == it.id },
                onSelect = { cfg = cfg.copy(engine = it.id) },
            )
            // The selection is kept even when the tier has no backend yet, so the page says it
            if (GlbEngines.fallsBack(cfg.engine)) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.m3dr_nowebview),
                    fontSize = 11.sp,
                    color = WarnAmber,
                )
            }
        }
    }
}