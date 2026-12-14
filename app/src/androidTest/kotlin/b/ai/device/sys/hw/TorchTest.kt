/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 10:07:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for torch control.
 *
 * The camera service cannot be mocked in an instrumented run, so only the
 * read only paths are exercised: enumerating flash capable ids and reading the
 * current state. Turning the torch on is deliberately not tested, because a
 * failing assertion would leave the user's flash lit.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.torch.Torch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TorchTest {

    @Test
    fun flashIdsAreUniqueAndStrings() {
        val ids = Torch.flashIds()
        assertTrue(ids.size == ids.toSet().size)
        assertTrue(ids.all { it.isNotBlank() })
    } //flash id list

    @Test
    fun stateNeverThrows() {
        val r = Torch.state()
        assertTrue(r.text.isNotBlank())
        //Either it reports a state or it explains why the device has no flash
        assertTrue(r.ok || r.text.contains("闪光灯"))
    } //state is safe

    @Test
    fun stateFailureCarriesPath() {
        val r = Torch.state()
        if (!r.ok) {
            assertTrue(r.text.startsWith("失败："))
            assertTrue(r.text.contains("设备："))
        }
    } //failure shape

    @Test
    fun strengthOutOfRangeIsRejectedBeforeTheCamera() {
        val r = Hw.run("torch_on", org.json.JSONObject().put("strength", 9))
        assertFalse(r.ok)
        assertTrue(r.text.contains("1..5"))
    } //strength validation
} //torch tests
