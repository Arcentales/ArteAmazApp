package com.arcentales.arteamazapp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary       = Verde80,
    secondary     = Dorado80,
    tertiary      = Terracota80,
    background    = FondoOscuro,
    surface       = SuperficieOscura,
    surfaceVariant= SuperficieMedia,
    error         = ColorError
)

private val LightColorScheme = lightColorScheme(
    primary   = Verde40,
    secondary = Dorado40,
    tertiary  = Terracota40,
    error     = ColorError
)

@Composable
fun ArteAmazTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,          // desactivado para usar nuestra paleta
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkColorScheme
        else      -> LightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography,
        content     = content
    )
}
