package com.gymsettracker.app

import android.app.Application
import com.gymsettracker.app.data.local.GymDatabase
import com.gymsettracker.app.data.repository.GymRepository
import com.gymsettracker.app.timer.RestTimerAlertHelper
import com.gymsettracker.app.timer.RestTimerController

class GymSetTrackerApp : Application() {

    val database: GymDatabase by lazy { GymDatabase.getInstance(this) }
    val repository: GymRepository by lazy { GymRepository(database) }
    val restTimerController: RestTimerController by lazy { RestTimerController(this) }

    override fun onCreate() {
        super.onCreate()
        RestTimerAlertHelper.ensureChannels(this)
    }
}
