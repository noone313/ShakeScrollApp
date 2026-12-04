package com.velo.engine

import android.util.Log

/** مؤقت لتشخيص مسار الهزة ← الإيماءة. يُحذف بعد تحديد السبب. */
object VeloDebug {
    const val TAG = "VeloDebug"

    /** يعرض السجل داخل ساحة الاختبار أيضاً حين يبدأ المحرك. */
    @Volatile
    var sink: ((String) -> Unit)? = null

    fun d(msg: String) {
        Log.d(TAG, msg)
        sink?.invoke(msg)
    }
}
