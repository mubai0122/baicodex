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

class MainState<T>(initial: T) : MutableState<T> {
    @Volatile private var current: T = initial

    @Volatile private var revState: MutableIntState? = null

    @Volatile private var queued = false

    private val main: Handler by lazy { Handler(Looper.getMainLooper()) }

    private fun rev(): MutableIntState = revState ?: mutableIntStateOf(0).also { revState = it }

    override var value: T
        get() {

            if (onMain()) rev().intValue
            return current
        }
        set(v) {

            if (current == v) return
            current = v
            bump()
        }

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

class MainStateMap<K, V> : java.util.concurrent.ConcurrentHashMap<K, V>() {

    @Volatile private var revState: MutableIntState? = null

    @Volatile private var queued = false

    private val main: Handler by lazy { Handler(Looper.getMainLooper()) }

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
