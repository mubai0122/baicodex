/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the usage report seeds.
 *
 * The DRM uuid and the report path used to be literals inside the usage reporter. They are build
 * seeds now and nothing sensitive stays in the sources, so a missing seed must disable the report
 * instead of falling back to a compiled in value.
 */

package b.ai.core.cfg.seed

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SeedsUsageTest {

    // An injected uuid survives in lower case, the form MediaDrm accepts
    @Test
    fun injectedUuidIsKeptInLowerCase() {
        assertEquals(
            "11111111-2222-3333-4444-555555555555",
            Seeds.usageUuidOf("11111111-2222-3333-4444-555555555555"),
        )
        assertEquals(
            "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
            Seeds.usageUuidOf("  AAAAAAAA-BBBB-CCCC-DDDD-EEEEEEEEEEEE  "),
        )
    }

    // A malformed seed is dropped instead of throwing on every boot
    @Test
    fun malformedUuidResolvesToEmpty() {
        assertEquals("", Seeds.usageUuidOf(""))
        assertEquals("", Seeds.usageUuidOf("not-a-uuid"))
        assertEquals("", Seeds.usageUuidOf("edef8ba9-79d6-4ace-a3c8-27dcd51d21e"))
    }

    // An empty path seed disables the report instead of falling back to a compiled in path
    @Test
    fun emptyPathResolvesToEmpty() {
        assertEquals("", Seeds.usagePathOf(""))
        assertEquals("", Seeds.usagePathOf("   "))
    }

    // A path seed without the leading slash is normalised instead of yielding a broken url
    @Test
    fun pathSeedAlwaysStartsWithASlash() {
        assertEquals("/api/v2/use", Seeds.usagePathOf("api/v2/use"))
        assertEquals("/api/v2/use", Seeds.usagePathOf("/api/v2/use"))
    }

    // The resolved getters answer exactly what this build injected, empty when nothing was
    @Test
    fun resolvedSeedsMatchTheInjectedBuildConfig() {
        assertEquals(BuildConfig.SEED_USAGE_WIDEVINE.trim().lowercase(), Seeds.usageWidevine())
        assertTrue(Seeds.usagePath().isEmpty() || Seeds.usagePath().startsWith("/"))
    }
}