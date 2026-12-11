package com.nozqan.turkcezeka

import android.app.Application
import androidx.room.Room
import com.nozqan.turkcezeka.data.AppDatabase
import com.nozqan.turkcezeka.data.AssistantRepository
import com.nozqan.turkcezeka.data.SecretStore
import com.nozqan.turkcezeka.data.SettingsRepository

class TurkceZekaApplication : Application() {
    lateinit var repository: AssistantRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = Room.databaseBuilder(this, AppDatabase::class.java, "turkce_zeka.db").build()
        val settings = SettingsRepository(this)
        repository = AssistantRepository(
            database = database,
            settings = settings,
            secretStore = SecretStore(this),
            contentResolver = contentResolver,
            context = this
        )
    }
}
