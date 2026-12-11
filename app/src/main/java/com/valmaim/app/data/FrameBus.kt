package com.valmaim.app.data

import android.graphics.Bitmap
import java.util.concurrent.atomic.AtomicLong

class FrameBus {

    private val lock = Any()
    private val pool = ArrayDeque<Bitmap>(RING)
    private var latest: Bitmap? = null

    val published = AtomicLong()
    val dropped = AtomicLong()

    fun publish(frame: Bitmap) {
        synchronized(lock) {
            val previous = latest
            latest = frame
            published.incrementAndGet()
            if (previous != null) {
                if (pool.size < RING) {
                    pool.addLast(previous)
                } else {
                    dropped.incrementAndGet()
                    if (!previous.isRecycled) previous.recycle()
                }
            }
        }
    }

    fun take(): Bitmap? = synchronized(lock) {
        val f = latest
        latest = null
        f
    }

    fun release(frame: Bitmap) {
        synchronized(lock) {
            if (frame.isRecycled) return
            if (pool.size < RING) pool.addLast(frame) else frame.recycle()
        }
    }

    fun obtain(width: Int, height: Int): Bitmap {
        synchronized(lock) {
            val reuse = pool.firstOrNull {
                it.width == width && it.height == height && !it.isRecycled
            }
            if (reuse != null) {
                pool.remove(reuse)
                return reuse
            }
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    fun clear() {
        synchronized(lock) {
            latest?.let { if (!it.isRecycled) it.recycle() }
            latest = null
            pool.forEach { if (!it.isRecycled) it.recycle() }
            pool.clear()
        }
    }

    fun pending(): Int = synchronized(lock) { if (latest != null) 1 else 0 }

    private companion object {
        const val RING = 3
    }
}
