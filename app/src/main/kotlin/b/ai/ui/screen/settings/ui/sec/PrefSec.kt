/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-09 19:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.ui.sec

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.screen.settings.kit.PetEntryRow
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn

internal fun LazyListScope.uiPrefSec(onOpenPet: () -> Unit) {
    item {
        SectionTitle(stringResource(R.string.se_pg_pref), stringResource(R.string.se_pg_pref_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pg_pref))

        SeCard {
            CapSwitch(
                stringResource(R.string.se_haptic_switch),
                stringResource(R.string.se_haptic_switch_d),
                Cfg.hapticSwitch,
            ) {
                Cfg.hapticSwitch = it
            }
        }
    }
    item {
        Spacer(Modifier.height(10.dp))

        SeCard {
            CapSwitch(
                stringResource(R.string.se_file_chip),
                stringResource(R.string.se_file_chip_d),
                Cfg.fileChip,
            ) {
                Cfg.fileChip = it
            }
        }
    }
    item {
        Spacer(Modifier.height(10.dp))

        SeCard {
            PetEntryRow(onOpenPet)
            Spacer(Modifier.height(10.dp))

            CapSwitch(
                stringResource(R.string.se_enter_send),
                if (Cfg.enterSend) stringResource(R.string.se_enter_send_on)
                else stringResource(R.string.se_enter_send_off),
                Cfg.enterSend,
            ) {
                Cfg.enterSend = it
            }
        }
    }
}
