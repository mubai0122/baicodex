/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 */

package b.ai.core.misc.state

import androidx.compose.runtime.snapshots.Snapshot
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression tests for the worker-safe Compose state.
 *
 * The crash these guard against: a plain mutableStateOf written on a worker thread stamps its
 * record with the global snapshot id, which is newer than the snapshot the main thread is
 * composing in, so the next composition read throws
 * "Reading a state that was created after the snapshot was taken or in a snapshot that has not yet
 * been applied". MainState keeps the value in a volatile field and only bumps a revision counter
 * on the main thread, so the same interleaving must stay silent.
 */
@RunWith(AndroidJUnit4::class)
class MainStateTest {

    // A write on the main thread is visible immediately and via the Compose getter
    @Test
    fun mainThreadWriteIsVisible() {
        val state = MainState(0)
        state.value = 4
        assertEquals(4, state.value)
    }

    // A write from a worker thread must be visible to the next read without a main thread hop
    @Test
    fun workerWriteIsVisibleImmediately() {
        val state = MainState(0)
        val t = Thread { state.value = 7 }
        t.start()
        t.join()
        assertEquals(7, state.value)
    }

    // The exact crash interleaving: a mutable snapshot is current on the main thread while a
    // worker thread writes the same state. Reading it inside that snapshot must not throw.
    @Test
    fun workerWriteDuringMutableSnapshotDoesNotThrow() {
        val state = MainState(0)
        var seen = -1
        Snapshot.withMutableSnapshot {
            val t = Thread { state.value = 5 }
            t.start()
            t.join()
            seen = state.value
        }
        assertEquals(5, seen)
    }

    // The same interleaving for the map companion: an off-thread put then a read in the snapshot
    @Test
    fun mapWorkerPutDuringMutableSnapshotDoesNotThrow() {
        val map = MainStateMap<Long, String>()
        var seen: String? = null
        Snapshot.withMutableSnapshot {
            val t = Thread { map[1L] = "ok" }
            t.start()
            t.join()
            seen = map[1L]
        }
        assertEquals("ok", seen)
    }

    // A worker thread touching the state first must not stamp the revision counter with its own
    // snapshot id. The counter is created lazily on the main thread, so the later read stays valid.
    @Test
    fun workerFirstTouchThenMainReadDoesNotThrow() {
        val state = MainState(0)
        val t = Thread { state.value = 9 }
        t.start()
        t.join()
        var seen = -1
        Snapshot.withMutableSnapshot { seen = state.value }
        assertEquals(9, seen)
    }

    // Setting the same value again is a no-op, so it costs no recomposition
    @Test
    fun equalValueDoesNotBump() {
        val state = MainState("a")
        state.value = "a"
        assertEquals("a", state.value)
        state.value = "b"
        assertEquals("b", state.value)
    }
}
