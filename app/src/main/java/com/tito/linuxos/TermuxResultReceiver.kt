package com.tito.linuxos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TermuxResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val resultBundle = intent.getBundleExtra("result")
        val stdout = resultBundle?.getString("stdout").orEmpty()
        val stderr = resultBundle?.getString("stderr").orEmpty()
        val error = resultBundle?.getString("errmsg").orEmpty()
        val exitCode = resultBundle?.getInt("exitCode", Int.MIN_VALUE)
        val text = buildString {
            if (stdout.isNotBlank()) append(stdout.trimEnd())
            if (stderr.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append("stderr:\n")
                append(stderr.trimEnd())
            }
            if (error.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append("Termux error: ")
                append(error.trim())
            }
            if (exitCode != null && exitCode != Int.MIN_VALUE) {
                if (isNotEmpty()) append("\n\n")
                append("Exit code: ")
                append(exitCode)
            }
            if (isEmpty()) append("Termux returned no output.")
        }.takeLast(12_000)

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RESULT, text)
            .apply()
        context.sendBroadcast(Intent(ACTION).setPackage(context.packageName))
    }

    companion object {
        const val ACTION = "com.tito.linuxos.TERMUX_RESULT"
        const val PREFS = "termux_results"
        const val KEY_RESULT = "latest_result"
        const val EXTRA_REQUEST_CODE = "request_code"
    }
}
