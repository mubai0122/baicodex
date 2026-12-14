/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the hardware failure log format.
 *
 * The log is the only thing the model sees when a vendor quirk breaks an action, so
 * the line order, the field names and the truncation limit are part of the contract,
 * not cosmetics. A regression here silently turns every diagnosis into a guess.
 */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OutTest {

    @Test
    fun failureCarriesActionAndDevice() {
        val r = Log.fail("打开 WiFi", "root 成功", "no reason", "先给 root")
        assertFalse(r.ok)
        assertTrue(r.text.startsWith("失败：打开 WiFi"))
        assertTrue(r.text.contains("设备："))
        assertTrue(r.text.contains("路径：root 成功"))
        assertTrue(r.text.contains("原因：no reason"))
        assertTrue(r.text.contains("建议：先给 root"))
    } //failure keeps every field

    @Test
    fun blankCauseIsOmitted() {
        val r = Log.fail("关闭手电筒", "API", "   ", null)
        assertTrue(r.text.contains("路径：API"))
        assertFalse(r.text.contains("原因："))
        assertFalse(r.text.contains("建议："))
    } //optional fields stay out

    @Test
    fun longCauseIsTrimmed() {
        val r = Log.fail("调亮度", "shell", "x".repeat(1000), null)
        val line = r.text.lineSequence().first { it.contains("原因：") }
        //The cap is 300 characters after the prefix
        assertEquals(300, line.removePrefix("  原因：").trim().length)
    } //cause truncation

    @Test
    fun deviceLineNamesRomAndApi() {
        val d = Log.device()
        assertTrue(d.contains("Android"))
        assertTrue(d.contains("API"))
        assertTrue(d.contains("/"))
    } //device identity

    @Test
    fun successWithoutDetailIsOneLine() {
        val r = Log.done("手电筒已打开")
        assertTrue(r.ok)
        assertEquals("手电筒已打开", r.text)
        assertFalse(r.text.contains("\n"))
    } //short success

    @Test
    fun successWithDetailAppendsParenthetical() {
        val r = Log.done("亮度已调到 50%", "raw=128 / 1..255")
        assertTrue(r.ok)
        assertEquals("亮度已调到 50%（raw=128 / 1..255）", r.text)
    } //success detail

    @Test
    fun pathLabelsAreDistinct() {
        val labels = Path.entries.map { it.label }
        assertEquals(labels.size, labels.toSet().size)
    } //path labels
}