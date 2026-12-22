package com.momentum.fx.engine.ai

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Real-time 3D camera orientation & Earth gravity state driven by hardware IMU sensors.
 *  - worldShiftX / worldShiftY: perspective UV parallax offset so world-pinned VFX stay
 *    anchored in 3D room/street space as the user pans the phone (zero "glass sticker" feel!).
 *  - gravityX / gravityY: unit 2D downward gravity direction in screen UV space (default 0, +1)
 *    so fire flames, sparks & curling smoke always rise straight UP toward the real sky!
 */
data class GyroPhysicsState(
    val worldShiftX: Float = 0f,
    val worldShiftY: Float = 0f,
    val gravityX: Float = 0f,
    val gravityY: Float = 1f,
    val hasHardwareSensor: Boolean = false
)

class GyroWorldTracker(
    context: Context,
    private val onStateChanged: (GyroPhysicsState) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val gravitySensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val rotMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private var hasOrigin = false
    private var originAzimuth = 0f
    private var originPitch = 0f

    private var smoothShiftX = 0f
    private var smoothShiftY = 0f
    private var smoothGravX = 0f
    private var smoothGravY = 1f

    fun start() {
        hasOrigin = false
        rotationSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gravitySensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun recenter() {
        hasOrigin = false
        smoothShiftX = 0f
        smoothShiftY = 0f
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                SensorManager.getOrientation(rotMatrix, orientation)
                // orientation: [0]=azimuth(yaw), [1]=pitch, [2]=roll (radians)
                val azimuth = orientation[0]
                val pitch = orientation[1]

                if (!hasOrigin) {
                    originAzimuth = azimuth
                    originPitch = pitch
                    hasOrigin = true
                }

                // Shortest angular wrap for azimuth across -PI..+PI
                var dYaw = azimuth - originAzimuth
                while (dYaw > Math.PI) dYaw -= (2.0 * Math.PI).toFloat()
                while (dYaw < -Math.PI) dYaw += (2.0 * Math.PI).toFloat()
                val dPitch = pitch - originPitch

                // Map ~55deg vertical / ~42deg horizontal phone camera FOV to screen UV parallax
                val targetShiftX = (-dYaw * 0.92f).coerceIn(-0.42f, 0.42f)
                val targetShiftY = (dPitch * 0.85f).coerceIn(-0.42f, 0.42f)

                smoothShiftX += (targetShiftX - smoothShiftX) * 0.25f
                smoothShiftY += (targetShiftY - smoothShiftY) * 0.25f

                // Slowly recenter drift when held near neutral so long takes never saturate
                originAzimuth += dYaw * 0.0025f
                originPitch += dPitch * 0.0025f

                emit()
            }
            Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> {
                // Android sensor X points right, Y points up in portrait; screen UV Y points down
                val ax = -event.values[0]
                val ay = event.values[1]
                val len = hypot(ax.toDouble(), ay.toDouble()).toFloat()
                if (len > 1.5f) {
                    val nx = (ax / len).coerceIn(-1f, 1f)
                    val ny = (ay / len).coerceIn(-1f, 1f)
                    smoothGravX += (nx - smoothGravX) * 0.22f
                    smoothGravY += (ny - smoothGravY) * 0.22f
                    // Normalize smoothly
                    val gl = hypot(smoothGravX.toDouble(), smoothGravY.toDouble()).toFloat().coerceAtLeast(0.001f)
                    smoothGravX /= gl
                    smoothGravY /= gl
                    emit()
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun emit() {
        onStateChanged(
            GyroPhysicsState(
                worldShiftX = smoothShiftX,
                worldShiftY = smoothShiftY,
                gravityX = smoothGravX,
                gravityY = smoothGravY,
                hasHardwareSensor = rotationSensor != null || gravitySensor != null
            )
        )
    }

    companion object {
        /** Pure JVM-testable helper mapping tilt angle (radians, 0 = upright portrait) to UV downward gravity. */
        fun gravityFromRollRadians(rollRad: Float): Pair<Float, Float> {
            val gx = sin(rollRad)
            val gy = kotlin.math.cos(rollRad)
            val ang = atan2(gx, gy)
            return sin(ang) to kotlin.math.cos(ang)
        }
    }
}
