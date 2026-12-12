package com.eyeverya.eyecontrol

import com.eyeverya.eyecontrol.data.CalibrationQuality
import com.eyeverya.eyecontrol.data.GazeFeatures
import com.eyeverya.eyecontrol.data.LightingCondition
import com.eyeverya.eyecontrol.vision.CalibrationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibrationEngineTest {

    @Test
    fun ninePointRidgeRegression_recoversScreenMappingWithLowRmsError() {
        val engine = CalibrationEngine(regularizationLambda = 0.005)
        val samples = mutableListOf<CalibrationEngine.CalibrationSample>()

        // Synthetic optical mapping: non-linear gaze displacement across 9 points
        for (target in CalibrationEngine.NINE_POINT_TARGETS) {
            val rx = (target.normX - 0.5f) * 1.4f
            val ry = (target.normY - 0.5f) * 1.3f
            val yaw = (target.normX - 0.5f) * 0.25f
            val pitch = (target.normY - 0.5f) * 0.20f

            repeat(6) { idx ->
                val jitter = (idx - 2.5f) * 0.006f
                val f = GazeFeatures(
                    leftIrisRelX = rx + jitter,
                    leftIrisRelY = ry - jitter,
                    rightIrisRelX = rx - jitter,
                    rightIrisRelY = ry + jitter,
                    combinedIrisX = rx + jitter,
                    combinedIrisY = ry - jitter,
                    headYawNorm = yaw,
                    headPitchNorm = pitch,
                    headRollDeg = 0f,
                    interOcularPx = 110f,
                    leftEyeOpenProb = 0.95f,
                    rightEyeOpenProb = 0.95f,
                    confidence = 0.92f,
                    lightingCondition = LightingCondition.OPTIMAL,
                    meanLuminance = 135f,
                    timestampMs = idx * 45L
                )
                samples.add(
                    CalibrationEngine.CalibrationSample(
                        targetNormX = target.normX,
                        targetNormY = target.normY,
                        features = f.toFeatureVector()
                    )
                )
            }
        }

        val model = engine.fit(samples, screenWidthPx = 1080, screenHeightPx = 2400)
        assertTrue("RMS normalized error should be < 0.03, was ${model.rmsErrorNorm}", model.rmsErrorNorm < 0.03f)
        assertEquals(CalibrationQuality.EXCELLENT, model.quality)

        // Verify center gaze predicts near center of 1080x2400 viewport
        val centerFeature = GazeFeatures(
            leftIrisRelX = 0f,
            leftIrisRelY = 0f,
            rightIrisRelX = 0f,
            rightIrisRelY = 0f,
            combinedIrisX = 0f,
            combinedIrisY = 0f,
            headYawNorm = 0f,
            headPitchNorm = 0f,
            headRollDeg = 0f,
            interOcularPx = 110f,
            leftEyeOpenProb = 0.95f,
            rightEyeOpenProb = 0.95f,
            confidence = 0.95f,
            lightingCondition = LightingCondition.OPTIMAL,
            meanLuminance = 135f,
            timestampMs = 1000L
        )
        val (px, py) = engine.predictScreenPoint(centerFeature, model, 1080, 2400, 1.0f)
        assertEquals(540f, px, 25f)
        assertEquals(1200f, py, 35f)
    }
}
