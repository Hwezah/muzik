package com.example.musicclient

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.musicclient.data.AppPreferences
import com.example.musicclient.data.InnerTubeClient
import com.example.musicclient.player.PlayerController
import com.example.musicclient.ui.MusicClientApp

class MainActivity : ComponentActivity() {

    private lateinit var prefs: AppPreferences
    private lateinit var innerTube: InnerTubeClient
    private lateinit var playerController: PlayerController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        prefs = AppPreferences(applicationContext)
        innerTube = InnerTubeClient()
        playerController = PlayerController(applicationContext, innerTube)
        playerController.connect()

        setContent {
            MusicClientApp(
                prefs = prefs,
                innerTube = innerTube,
                player = playerController
            )
        }
    }

    override fun onDestroy() {
        playerController.release()
        super.onDestroy()
    }
}
