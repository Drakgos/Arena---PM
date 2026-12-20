package pt.ipt.tpsi.quizarena.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Lê o acelerómetro e converte-o em inclinação no referencial do ecrã (portrait):
 * x positivo = inclinar para a direita, y positivo = inclinar para baixo (topo levantado).
 * Os valores são normalizados por g (≈ -1..1) e nunca saem do dispositivo.
 */
class TiltSensor(context: Context, private val onTilt: (x: Float, y: Float) -> Unit) : SensorEventListener {

    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val isAvailable: Boolean get() = accelerometer != null

    // Filtro passa-baixo simples para suavizar o tremor da mão.
    private var fx = 0f
    private var fy = 0f
    private var first = true

    fun start() {
        first = true
        accelerometer?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() = manager.unregisterListener(this)

    override fun onSensorChanged(event: SensorEvent) {
        val sx = -event.values[0] / SensorManager.GRAVITY_EARTH
        val sy = event.values[1] / SensorManager.GRAVITY_EARTH
        if (first) { fx = sx; fy = sy; first = false } else {
            fx += ALPHA * (sx - fx)
            fy += ALPHA * (sy - fy)
        }
        onTilt(fx, fy)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object { const val ALPHA = 0.25f }
}
