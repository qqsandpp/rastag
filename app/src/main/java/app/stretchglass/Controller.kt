package app.stretchglass

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import rikka.shizuku.Shizuku
import kotlin.concurrent.thread
import kotlin.math.sqrt

enum class Link { NotRunning, NeedPermission, Connecting, Ready }

const val GAME = "com.axlebolt.standoff2"
private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"
private const val REQUEST_CODE = 4242

class Controller(private val app: Application) {

    private val prefs = app.getSharedPreferences("stretchglass", Context.MODE_PRIVATE)
    private var service: IShellService? = null
    private var binding = false

    var link by mutableStateOf(Link.NotRunning)
        private set
    var nativeW by mutableIntStateOf(0)
        private set
    var nativeH by mutableIntStateOf(0)
        private set
    var current by mutableStateOf<String?>(null)
        private set
    var log by mutableStateOf("")
        private set

    var ratio by mutableFloatStateOf(prefs.getFloat("ratio", 4f / 3f))
    var sens by mutableStateOf(prefs.getString("sens", "0.50") ?: "0.50")
        private set
    var autoRestore by mutableStateOf(prefs.getBoolean("auto", true))
        private set

    val gameInstalled: Boolean
        get() = try {
            app.packageManager.getPackageInfo(GAME, 0); true
        } catch (_: Exception) {
            false
        }

    // ---------- расчёты ----------

    private val shortSide get() = minOf(nativeW, nativeH)
    private val longSide get() = maxOf(nativeW, nativeH)
    private val portraitNative get() = nativeW <= nativeH

    /** Родной аспект экрана (длинная / короткая), например 2.22 для 20:9. */
    val maxRatio: Float get() = if (shortSide > 0) longSide.toFloat() / shortSide else 2f
    val sliderMax: Float get() = maxRatio.coerceAtLeast(1.3f)

    /** Размер для `wm size` в «естественной» ориентации экрана. */
    fun targetSize(): Pair<Int, Int> {
        if (shortSide == 0) return 0 to 0
        val r = ratio.coerceIn(1.2f, sliderMax)
        val l = ((shortSide * r).toInt() / 2) * 2
        return if (portraitNative) shortSide to l else l to shortSide
    }

    /** Во сколько раз сжалась длинная сторона (по ней идёт поворот влево-вправо). */
    private val xScale: Float
        get() {
            val (w, h) = targetSize()
            val l = maxOf(w, h)
            return if (longSide > 0 && l > 0) l.toFloat() / longSide else 1f
        }

    /** Множитель сенсы, чтобы горизонталь ощущалась как на родном экране. */
    val yawMul: Float get() = 1f / xScale

    /** Множитель «золотой середины» между горизонталью и вертикалью. */
    val balancedMul: Float get() = 1f / sqrt(xScale)

    // ---------- Shizuku ----------

    private val args = Shizuku.UserServiceArgs(ComponentName(app.packageName, ShellService::class.java.name))
        .processNameSuffix("shell")
        .daemon(true)
        .version(1)

    private val conn = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            binding = false
            if (binder != null && binder.pingBinder()) {
                service = IShellService.Stub.asInterface(binder)
                link = Link.Ready
                readDisplay()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            binding = false
            refresh()
        }
    }

    private val onBinder = Shizuku.OnBinderReceivedListener { refresh() }
    private val onDead = Shizuku.OnBinderDeadListener {
        service = null
        binding = false
        refresh()
    }
    private val onPermission = Shizuku.OnRequestPermissionResultListener { _, result ->
        if (result == PackageManager.PERMISSION_GRANTED) refresh()
        else log = "Доступ не выдан"
    }

    init {
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onDead)
        Shizuku.addRequestPermissionResultListener(onPermission)
    }

    fun refresh() {
        link = when {
            !Shizuku.pingBinder() -> Link.NotRunning
            Shizuku.isPreV11() -> Link.NotRunning
            Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> Link.NeedPermission
            service != null -> Link.Ready
            else -> Link.Connecting
        }
        if (link == Link.Connecting && !binding) {
            binding = true
            Shizuku.bindUserService(args, conn)
        }
    }

    fun requestPermission() {
        if (Shizuku.shouldShowRequestPermissionRationale()) {
            log = "Доступ отклонён насовсем. Выдай его в Shizuku → Авторизованные приложения."
        } else {
            Shizuku.requestPermission(REQUEST_CODE)
        }
    }

    fun openShizuku() {
        val i = app.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)
        if (i == null) {
            log = "Shizuku не установлен"
        } else {
            app.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun dispose() {
        Shizuku.removeBinderReceivedListener(onBinder)
        Shizuku.removeBinderDeadListener(onDead)
        Shizuku.removeRequestPermissionResultListener(onPermission)
        try {
            Shizuku.unbindUserService(args, conn, false) // false: сервис с watcher остаётся жить
        } catch (_: Throwable) {
        }
    }

    // ---------- действия ----------

    fun updateSens(v: String) {
        sens = v.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
        save()
    }

    fun setAuto(v: Boolean) {
        autoRestore = v
        save()
    }

    private fun save() {
        prefs.edit()
            .putFloat("ratio", ratio)
            .putString("sens", sens)
            .putBoolean("auto", autoRestore)
            .apply()
    }

    private fun sh(cmd: String, done: (String) -> Unit = {}) {
        val s = service ?: run { log = "Нет связи с Shizuku"; return }
        thread {
            val out = try {
                s.exec(cmd)
            } catch (e: Throwable) {
                "Ошибка: ${e.message}"
            }
            done(out)
        }
    }

    fun readDisplay() = sh("wm size; wm density") { out ->
        Regex("Physical size: (\\d+)x(\\d+)").find(out)?.destructured?.let { (w, h) ->
            nativeW = w.toInt()
            nativeH = h.toInt()
        }
        current = Regex("Override size: (\\d+x\\d+)").find(out)?.groupValues?.get(1)
    }

    fun apply(launch: Boolean) {
        save()
        val (w, h) = targetSize()
        if (w == 0) {
            log = "Размер экрана ещё не получен"
            return
        }
        val s = service ?: run { log = "Нет связи с Shizuku"; return }
        thread {
            try {
                s.exec("wm size ${w}x$h")
                if (launch) {
                    if (autoRestore) s.watch(GAME)
                    val r = s.exec("monkey -p $GAME -c android.intent.category.LAUNCHER 1")
                    log = if (r.contains("No activities found")) "Standoff 2 не установлен" else "Запущено в ${w}×$h"
                } else {
                    log = "Применено ${w}×$h"
                }
                readDisplay()
            } catch (e: Throwable) {
                log = "Ошибка: ${e.message}"
            }
        }
    }

    fun reset() = sh("wm size reset; wm density reset") {
        log = "Экран сброшен"
        readDisplay()
    }
}
