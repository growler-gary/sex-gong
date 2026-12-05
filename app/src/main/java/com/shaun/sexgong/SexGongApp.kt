package com.shaun.sexgong

import android.app.Application
import com.shaun.sexgong.data.AppDatabase
import com.shaun.sexgong.data.SexGongRepository

class SexGongApp : Application() {
    lateinit var repository: SexGongRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.get(this)
        repository = SexGongRepository(db)
        NotificationHelper.ensureChannel(this)
    }
}
