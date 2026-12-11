package com.valmaim.app.data

import com.valmaim.app.aim.Engine

object Holder {

    @Volatile
    var engine: Engine? = null

    val armed: Boolean get() = engine?.armed == true

    fun arm() { engine?.arm() }

    fun disarm() { engine?.disarm() }

    fun panic() { engine?.panic() }

    fun toggle() {
        val e = engine ?: return
        if (e.armed) e.disarm() else e.arm()
    }
}
