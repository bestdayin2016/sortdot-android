package com.sortdot.watcher

import android.app.Application
import com.sortdot.watcher.data.SortRepository

class SortDotApp : Application() {
    lateinit var repository: SortRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = SortRepository(this)
    }
}
