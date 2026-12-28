package app.stretchglass

import kotlin.system.exitProcess

/**
 * Запускается Shizuku в отдельном процессе с правами shell (uid 2000).
 * Здесь можно выполнять `wm size`, `monkey`, `dumpsys` и т.д.
 */
class ShellService : IShellService.Stub() {

    @Volatile
    private var watching = false

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: String): String = sh(command)

    /**
     * Ждёт, пока игра окажется в фокусе, и сбрасывает размер/плотность экрана,
     * когда она закрыта. Работает в процессе shell, поэтому сброс сработает,
     * даже если само приложение убито системой.
     */
    override fun watch(pkg: String) {
        if (watching) return
        watching = true
        Thread {
            try {
                val started = System.currentTimeMillis()
                var seen = false
                var misses = 0
                while (true) {
                    Thread.sleep(2000)
                    val focus = sh("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'")
                    if (focus.contains(pkg)) {
                        seen = true
                        misses = 0
                    } else {
                        misses++
                        val gone = seen && misses >= 3
                        val neverStarted = !seen && System.currentTimeMillis() - started > 90_000
                        if (gone || neverStarted) break
                    }
                }
            } catch (_: Throwable) {
            }
            sh("wm size reset; wm density reset")
            watching = false
        }.start()
    }

    private fun sh(cmd: String): String {
        val p = ProcessBuilder("sh", "-c", cmd).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        return out.trim()
    }
}
