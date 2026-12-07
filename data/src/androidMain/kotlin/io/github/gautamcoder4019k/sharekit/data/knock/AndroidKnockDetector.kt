package io.github.gautamcoder4019k.sharekit.data.knock

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.annotation.Single

@Single(binds = [KnockDetector::class])
class AndroidKnockDetector(context: Context) : KnockDetector {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val accelerometer = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    override val available = accelerometer != null

    override fun knocks(): Flow<Unit> {
        val sensors = sensors ?: return emptyFlow()
        val accelerometer = accelerometer ?: return emptyFlow()
        return callbackFlow {
            val filter = KnockFilter()
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val (x, y, z) = event.values
                    if (filter.add(event.timestamp / 1e9, x.toDouble(), y.toDouble(), z.toDouble())) trySend(Unit)
                }

                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
            }
            sensors.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_FASTEST)
            awaitClose { sensors.unregisterListener(listener) }
        }
    }
}
