package com.mikazuki.pocketfamiliar.service

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mikazuki.pocketfamiliar.util.BatteryMonitor
import com.mikazuki.pocketfamiliar.util.StepTracker
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServiceListenerRegistrationInstrumentedTest {
    @Test
    fun batteryAndStepRegistrationsTolerateRepeatedStartAndStop() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val batteryMonitor = BatteryMonitor(context)
        batteryMonitor.register()
        batteryMonitor.register()
        batteryMonitor.unregister()
        batteryMonitor.unregister()

        val stepTracker = StepTracker(context) { }
        stepTracker.register()
        stepTracker.register()
        stepTracker.unregister()
        stepTracker.unregister()
    }
}
