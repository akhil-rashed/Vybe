package com.vybe.app

import android.app.Application
import com.vybe.app.data.Prefs
import com.vybe.app.data.VybeDb
import com.vybe.app.playback.Fx

class VybeApp : Application() {
    lateinit var db: VybeDb
        private set

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Fx.init(this)
        db = VybeDb.build(this)
    }
}
