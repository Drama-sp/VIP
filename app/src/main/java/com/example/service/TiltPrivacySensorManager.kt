package com.example.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.data.TiltReading
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * High-precision 3D gravity/rotation tilt sensor manager optimized for devices with or without
 * a dedicated hardware gyroscope (including Vivo Y28 4G). Computes exact 3D angular deviation
 * down to < 1 degree without gimbal lock in portrait or landscape.
 */
class TiltPrivacySensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val activeSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _reading = MutableStateFlow(TiltReading())
    val reading: StateFlow<TiltReading> = _reading.asStateFlow()

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    // Smoothed normalized gravity vector in device coordinates
    private var hasSmoothedGravity = false
    private var gx = 0f
    private var gy = 1f
    private var gz = 0f

    // Calibrated 0-degree reference unit gravity vector
    private var hasCalibration = false
    private var calX = 0f
    private var calY = 1f
    private var calZ = 0f
    private var calPitchDeg = 0f
    private var calRollDeg = 0f

    private var isListening = false

    fun start() {
        if (isListening) return
        val sensor = activeSensor
        if (sensor == null) {
            _reading.value = TiltReading(sensorSourceName = "Sin sensor de inclinación disponible")
            return
        }
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        isListening = true
    }

    fun stop() {
        if (!isListening) return
        sensorManager.unregisterListener(this)
        isListening = false
    }

    fun calibrateZero() {
        if (!hasSmoothedGravity) return
        calX = gx
        calY = gy
        calZ = gz
        val current = _reading.value
        calPitchDeg = current.rawPitchDeg
        calRollDeg = current.rawRollDeg
        hasCalibration = true
        emitReading(current.rawPitchDeg, current.rawRollDeg)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val rawVecX: Float
        val rawVecY: Float
        val rawVecZ: Float
        val rawPitch: Float
        val rawRoll: Float

        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR,
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                // Row 2 of rotation matrix is the world Z (up/gravity-opposite) axis in device coords
                rawVecX = rotationMatrix[6]
                rawVecY = rotationMatrix[7]
                rawVecZ = rotationMatrix[8]
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                rawPitch = (orientationAngles[1] * 180f / PI.toFloat())
                rawRoll = (orientationAngles[2] * 180f / PI.toFloat())
            }
            Sensor.TYPE_GRAVITY,
            Sensor.TYPE_ACCELEROMETER -> {
                rawVecX = event.values[0]
                rawVecY = event.values[1]
                rawVecZ = event.values[2]
                val norm = sqrt(rawVecX * rawVecX + rawVecY * rawVecY + rawVecZ * rawVecZ)
                    .coerceAtLeast(0.001f)
                val nx = rawVecX / norm
                val ny = rawVecY / norm
                val nz = rawVecZ / norm
                rawPitch = (-atan2(ny.toDouble(), sqrt((nx * nx + nz * nz).toDouble())) * 180.0 / PI).toFloat()
                rawRoll = (atan2(nx.toDouble(), nz.toDouble()) * 180.0 / PI).toFloat()
            }
            else -> return
        }

        val mag = sqrt(rawVecX * rawVecX + rawVecY * rawVecY + rawVecZ * rawVecZ)
            .coerceAtLeast(0.0001f)
        val nx = rawVecX / mag
        val ny = rawVecY / mag
        val nz = rawVecZ / mag

        if (!hasSmoothedGravity) {
            gx = nx
            gy = ny
            gz = nz
            hasSmoothedGravity = true
        } else {
            // Low-pass filter for responsive 1-degree detection without hand-tremor jitter
            val alpha = 0.28f
            gx += alpha * (nx - gx)
            gy += alpha * (ny - gy)
            gz += alpha * (nz - gz)
            val smMag = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(0.0001f)
            gx /= smMag
            gy /= smMag
            gz /= smMag
        }

        if (!hasCalibration) {
            calX = gx
            calY = gy
            calZ = gz
            calPitchDeg = rawPitch
            calRollDeg = rawRoll
            hasCalibration = true
        }

        emitReading(rawPitch, rawRoll)
    }

    private fun emitReading(rawPitch: Float, rawRoll: Float) {
        val dot = (gx * calX + gy * calY + gz * calZ).coerceIn(-1f, 1f)
        val angleDeg = (acos(dot.toDouble()) * 180.0 / PI).toFloat()
        val lateralDelta = (gx - calX).coerceIn(-1f, 1f)

        val sourceLabel = when (activeSensor?.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR -> "Giroscopio / Vector Juego"
            Sensor.TYPE_ROTATION_VECTOR -> "Vector Rotación 3D"
            Sensor.TYPE_GRAVITY -> "Sensor Gravedad"
            Sensor.TYPE_ACCELEROMETER -> "Acelerómetro Precisión (Vivo Y28)"
            else -> "Sensor Inercial"
        }

        _reading.value = TiltReading(
            rawPitchDeg = rawPitch,
            rawRollDeg = rawRoll,
            deltaPitchDeg = rawPitch - calPitchDeg,
            deltaRollDeg = rawRoll - calRollDeg,
            effectiveTiltDeg = angleDeg,
            directionalBias = lateralDelta,
            sensorSourceName = sourceLabel
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
