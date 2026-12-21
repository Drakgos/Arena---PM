package pt.ipt.tpsi.quizarena.sensor

import android.os.Build

/**
 * Deteta se a app está a correr no emulador do Android Studio. Usado apenas para mostrar as setas
 * de teste do circuito, porque o emulador não tem um acelerómetro que se possa inclinar com a mão.
 * Num telemóvel real devolve `false` e o circuito é controlado só pelo acelerómetro.
 */
object Emulator {
    val isRunning: Boolean by lazy {
        Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish") ||
            Build.PRODUCT.startsWith("sdk_") || Build.PRODUCT.contains("emulator") ||
            Build.FINGERPRINT.startsWith("generic") || Build.FINGERPRINT.contains("emulator") ||
            Build.MODEL.contains("Android SDK built for")
    }
}
