package com.xiong.focuslauncher.util

object RootUtils {

    fun isRootAvailable(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val output = process.inputStream.bufferedReader().readLine() ?: ""
            process.waitFor(10, java.util.concurrent.TimeUnit.SECONDS)
            process.destroy()
            output.contains("uid=0")
        } catch (_: Exception) {
            false
        }
    }

    fun runAsRoot(command: String) {
        try {
            Runtime.getRuntime().exec(arrayOf("su", "-c", command)).waitFor()
        } catch (_: Exception) {}
    }
}
