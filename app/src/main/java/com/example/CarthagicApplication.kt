package com.example

import android.app.Application
import com.example.data.MusicDatabase
import com.example.data.MusicRepository
import com.example.player.CarthagicAudioEngine

class CarthagicApplication : Application() {

    // Central Lightweight DI Container
    lateinit var database: MusicDatabase
    lateinit var repository: MusicRepository
    lateinit var audioEngine: CarthagicAudioEngine

    override fun onCreate() {
        super.onCreate()
        
        database = MusicDatabase.getDatabase(this)
        repository = MusicRepository(this, database.musicDao())
        
        val engine = CarthagicAudioEngine(this, repository)
        audioEngine = engine
    }
}
