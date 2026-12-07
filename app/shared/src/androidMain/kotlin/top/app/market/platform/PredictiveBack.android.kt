package top.app.market.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

actual fun isPredictiveBackSupported(): Boolean = true

actual fun isBlurSettingSupported(): Boolean = true

@Composable
actual fun ApplyPredictiveBackPreference(enabled: Boolean) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val appliedEnabled = remember { mutableStateOf(enabled) }
    LaunchedEffect(enabled) {
        if (enabled == appliedEnabled.value) return@LaunchedEffect
        setEnableOnBackInvokedCallback(context.applicationContext.applicationInfo, enabled)
        appliedEnabled.value = enabled
        activity?.recreate()
    }
}

private fun setEnableOnBackInvokedCallback(applicationInfo: ApplicationInfo, enabled: Boolean) {
    runCatching {
        val method = ApplicationInfo::class.java.getDeclaredMethod(
            "setEnableOnBackInvokedCallback",
            Boolean::class.javaPrimitiveType,
        )
        method.isAccessible = true
        method.invoke(applicationInfo, enabled)
    }.let { }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
