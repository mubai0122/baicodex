/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 *
 * System log settings: global on/off, rolling retention, read-only encryption state and a
 * small in-place viewer for today's plaintext log. Backed by core/data/log/Logs.kt.
 */

package b.ai.ui.screen.settings.agent

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.backup.Backups
import b.ai.core.data.log.Logs
import b.ai.ui.screen.settings.kit.FollowBlock
import b.ai.ui.screen.settings.kit.switchHaptic
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SeSwitch
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.tap
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Same day layout as Logs.kt, only used to locate today's file for the viewer.
private val DAY_FMT = SimpleDateFormat("yyyy-MM-dd", Locale.US)

// System log page: switches + retention + read-only encryption note + viewer.
internal fun LazyListScope.logSec() {
    item {
        SectionTitle(stringResource(R.string.se_pg_log), stringResource(R.string.se_pg_log_sub))
        SeCard {
            val haptic = switchHaptic()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.se_log_on), fontSize = 13.5.sp, color = TextPrimary)
                    Text(stringResource(R.string.se_log_on_sub), fontSize = 10.5.sp, color = TextSecondary)
                }
                SeSwitch(checked = Cfg.logOn, onCheckedChange = { haptic(); Cfg.logOn = it })
            }
            // Retention only matters while logging is on; the row slides away instead of popping.
            FollowBlock(Cfg.logOn) {
                KeepDaysField(Cfg.logKeepDays) {
                    Cfg.logKeepDays = it
                    Logs.purge()
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.se_log_crypt), fontSize = 13.5.sp, color = TextPrimary)
                    Text(
                        stringResource(R.string.se_log_crypt_sub),
                        fontSize = 10.5.sp,
                        color = TextSecondary
                    )
                }
                //Encryption is permanent: the switch shows state only and never flips.
                SeSwitch(checked = true, onCheckedChange = null, enabled = false)
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pg_log), stringResource(R.string.se_pg_log_sub))
        SeCard { LogTools() }
    }
}//system log page

// Log storage facts, today's plaintext viewer and the wipe action.
@Composable
private fun LogTools() {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var rev by remember { mutableStateOf(0) }
    val days = remember(rev) { Logs.days() }
    val dir = remember { Logs.root() }
    val size = remember(rev, dir) { Backups.sizeText(dir) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.se_log_stat), fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        Text(
            if (days.isEmpty()) stringResource(R.string.se_log_stat_none)
            else stringResource(R.string.se_log_stat_v, days.size, size),
            fontSize = 11.5.sp,
            color = TextSecondary
        )
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).tap {
            open = !open
            if (open) rev++
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.se_log_view),
            fontSize = 13.5.sp,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            if (open) stringResource(R.string.se_backup_hide) else stringResource(R.string.se_backup_show),
            fontSize = 12.sp,
            color = AccentBlue
        )
    }
    FollowBlock(open) {
        val today = remember(rev) { DAY_FMT.format(Date()) }
        val body = remember(rev, today) { Logs.read(today).takeLast(6000) }
        if (body.isBlank()) {
            Text(
                stringResource(R.string.se_log_none),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        } else {
            Text(
                body,
                fontSize = 10.5.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.se_log_wipe),
            fontSize = 13.5.sp,
            color = AccentBlue,
            modifier = Modifier.weight(1f).tap {
                val n = Logs.wipe()
                Toast.makeText(ctx, ctx.getString(R.string.se_log_wipe_ok, n), Toast.LENGTH_SHORT).show()
                rev++
            }
        )
    }
}//log tools block