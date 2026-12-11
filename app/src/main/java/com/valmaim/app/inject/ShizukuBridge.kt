package com.valmaim.app.inject

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.util.Log
import com.valmaim.app.ValMAimApp
import rikka.shizuku.Shizuku

object ShizukuBridge {

    private const val TAG = "ShizukuBridge"
    private const val REQUEST_CODE = 4001
    private const val VERSION = 1

    @Volatile
    var service: IInjection? = null
        private set

    @Volatile
    var bound: Boolean = false
        private set

    private var args: Shizuku.UserServiceArgs? = null
    private var initialised = false

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == REQUEST_CODE && result == PackageManager.PERMISSION_GRANTED) {
            bind()
        }
    }

    private val deathListener = Shizuku.OnBinderDeadListener {
        bound = false
        service = null
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = IInjection.Stub.asInterface(binder)
            bound = service != null
            runCatching { service?.setScale(1f) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            bound = false
        }
    }

    fun init(context: Context) {
        if (initialised) return
        initialised = true
        runCatching {
            Shizuku.addRequestPermissionResultListener(permissionListener)
            Shizuku.addBinderDeadListener(deathListener)
        }.onFailure { Log.w(TAG, "shizuku not installed", it) }
    }

    fun available(): Boolean = runCatching { !Shizuku.isPreV11() }.getOrDefault(false)

    fun hasPermission(): Boolean = runCatching {
        available() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun requestPermission() {
        runCatching {
            if (!available()) return
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                Shizuku.requestPermission(REQUEST_CODE)
            } else {
                bind()
            }
        }.onFailure { Log.w(TAG, "permission request failed", it) }
    }

    fun bind() {
        if (bound) return
        if (!hasPermission()) return
        runCatching {
            val component = ComponentName(ValMAimApp.ctx, InjectionService::class.java)
            val serviceArgs = Shizuku.UserServiceArgs(component)
            serviceArgs.daemon = false
            serviceArgs.processName = "valmaim_inject"
            serviceArgs.versionCode = VERSION
            serviceArgs.debuggable = false
            Shizuku.bindUserService(serviceArgs, connection)
        }.onFailure { Log.w(TAG, "bind failed", it) }
    }

    fun unbind() {
        val serviceArgs = args ?: return
        runCatching { Shizuku.unbindUserService(serviceArgs, connection, true) }
        service = null
        bound = false
        args = null
    }

    fun setScale(scale: Float) {
        runCatching { service?.setScale(scale) }
    }

    fun down(x: Int, y: Int) {
        runCatching { service?.down(x, y) }
    }

    fun move(x: Int, y: Int) {
        runCatching { service?.move(x, y) }
    }

    fun up() {
        runCatching { service?.up() }
    }

    fun ready(): Boolean = bound && service != null
}
