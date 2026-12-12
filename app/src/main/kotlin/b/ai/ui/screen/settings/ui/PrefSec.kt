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

package b.ai.ui.screen.settings.ui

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
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SectionTitle

// Preferences page: behaviour and touch related switches extracted from the minimal look page and the personalised page.
// Keeping them on a dedicated second level page lets the minimal look page hold only layout options
// and the personalised page hold only avatar and bubble options.
internal fun LazyListScope.uiPrefSec(onOpenPet: () -> Unit) {
    item {
        SectionTitle(stringResource(R.string.se_pg_pref), stringResource(R.string.se_pg_pref_sub))
        // Haptics: vibrate briefly whenever a settings switch is toggled
        SeCard {
            CapSwitch(
                stringResource(R.string.se_haptic_switch),
                stringResource(R.string.se_haptic_switch_d),
                Cfg.hapticSwitch
            ) { Cfg.hapticSwitch = it }
        }
    }
    item {
        Spacer(Modifier.height(10.dp))
        // File chip: render detected paths as an icon plus file name card inside chat text
        SeCard {
            CapSwitch(
                stringResource(R.string.se_file_chip),
                stringResource(R.string.se_file_chip_d),
                Cfg.fileChip
            ) { Cfg.fileChip = it }
        }
    }
    item {
        Spacer(Modifier.height(10.dp))
        // Desktop pet entry and Enter key behaviour share one card so the page stays compact
        SeCard {
            // Desktop pet: tapping the row opens the desktop pet settings page
            PetEntryRow(onOpenPet)
            Spacer(Modifier.height(10.dp))
            // Enter key: only meaningful with a physical keyboard; when disabled Enter inserts a new line only
            CapSwitch(
                stringResource(R.string.se_enter_send),
                if (Cfg.enterSend) stringResource(R.string.se_enter_send_on)
                else stringResource(R.string.se_enter_send_off),
                Cfg.enterSend
            ) { Cfg.enterSend = it }
        }
    }
} // Preferences page