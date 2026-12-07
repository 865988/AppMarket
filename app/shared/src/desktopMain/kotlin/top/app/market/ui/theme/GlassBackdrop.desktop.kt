package top.app.market.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

actual suspend fun loadWallpaperImageBitmap(path: String): ImageBitmap? = null

@Composable
actual fun rememberWallpaperPicker(onPicked: (String) -> Unit): () -> Unit = {}
