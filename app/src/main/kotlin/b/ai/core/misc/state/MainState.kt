/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 */

package b.ai.core.misc.state

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf

/**
 * Compose state that stays correct when a worker thread writes it.
 *
 * A plain mutableStateOf stamps every write with the writing thread's snapshot id. A write coming
 * from a worker thread lands on the global snapshot, whose id is newer than the snapshot the main
 * thread is composing in, so the next composition read throws
 * "Reading a state that was created after the snapshot was taken or in a snapshot that has not yet
 * been applied". Here the payload is a volatile field and only a revision counter (the thing
 * composition subscribes to) goes through Compose state; that counter is created and bumped on the
 * main thread, and reads made off the main thread never touch Compose state at all.
 */
class MainState<T>(initial: T) : MutableState<T> {
    @Volatile private var current: T = initial

    // Revision counter the composition subscribes to. Created lazily on the main thread so its
    // very first record does not carry a worker thread's snapshot id either.
    @Volatile private var revState: MutableIntState? = null

    // Coalesces queued bumps so a burst of worker writes costs one main thread tick
    @Volatile private var queued = false

    // Built on demand so constructing a state never needs the main looper to exist yet
    private val main: Handler by lazy { Handler(Looper.getMainLooper()) }

    // Must only be called on the main thread
    private fun rev(): MutableIntState = revState ?: mutableIntStateOf(0).also { revState = it }

    override var value: T
        get() {
            // Only the UI thread subscribes, worker reads stay off the snapshot system entirely
            if (onMain()) rev().intValue
            return current
        }
        set(v) {
            // Same structural equality rule as Compose's default policy: an identical value is a no-op
            if (current == v) return
            current = v
            bump()
        }

    // A bump from another thread is posted, so Compose state is only ever written on the main thread
    private fun bump() {
        if (onMain()) {
            rev().intValue += 1
            return
        }
        if (queued) return
        queued = true
        main.post {
            queued = false
            rev().intValue += 1
        }
    }

    override fun component1(): T = value

    override fun component2(): (T) -> Unit = { value = it }

    private fun onMain(): Boolean = Looper.getMainLooper() === Looper.myLooper()
}

/**
 * Map companion to [MainState] for the cases where a worker thread adds entries the UI observes.
 * Same idea: the payload is an ordinary concurrent map and only a main thread revision counter is
 * Compose state, so an off-thread put can never stamp a snapshot id the composition did not take.
 */
class MainStateMap<K, V> : java.util.concurrent.ConcurrentHashMap<K, V>() {
    // Revision counter the composition subscribes to. Created lazily on the main thread so its
    // very first record does not carry a worker thread's snapshot id either.
    @Volatile private var revState: MutableIntState? = null

    // Coalesces queued bumps so a burst of worker writes costs one main thread tick
    @Volatile private var queued = false

    // Built on demand so constructing the map never needs the main looper to exist yet
    private val main: Handler by lazy { Handler(Looper.getMainLooper()) }

    // Must only be called on the main thread
    private fun rev(): MutableIntState = revState ?: mutableIntStateOf(0).also { revState = it }

    private fun touch() {
        if (onMain()) {
            rev().intValue += 1
            return
        }
        if (queued) return
        queued = true
        main.post {
            queued = false
            rev().intValue += 1
        }
    }

    private fun onMain(): Boolean = Looper.getMainLooper() === Looper.myLooper()

    // Reads on the UI thread subscribe to the counter, worker reads stay off the snapshot system
    private fun observe() {
        if (onMain()) rev().intValue
    }

    override fun get(key: K): V? {
        observe()
        return super.get(key)
    }

    override fun containsKey(key: K): Boolean {
        observe()
        return super.containsKey(key)
    }

    override fun put(key: K, value: V): V? {
        val old = super.put(key, value)
        touch()
        return old
    }

    override fun putIfAbsent(key: K, value: V): V? {
        val old = super.putIfAbsent(key, value)
        if (old == null) touch()
        return old
    }

    override fun putAll(from: Map<out K, V>) {
        super.putAll(from)
        touch()
    }

    override fun remove(key: K): V? {
        val old = super.remove(key)
        touch()
        return old
    }

    override fun remove(key: K, value: V): Boolean {
        val ok = super.remove(key, value)
        if (ok) touch()
        return ok
    }

    override fun clear() {
        super.clear()
        touch()
    }
}