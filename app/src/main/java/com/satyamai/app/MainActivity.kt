package com.satyamai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var store: LocalStore
    private lateinit var credentialStore: SecureCredentialStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val recordingsDirectory = File(filesDir, "recordings")
        if (!recordingsDirectory.exists() && !recordingsDirectory.mkdirs()) {
            throw IllegalStateException("Could not create the private recordings directory.")
        }
        store = LocalStore(applicationContext)
        store.ensureSession()
        credentialStore = SecureCredentialStore(applicationContext)
        setContent {
            SatyamAITheme {
                SatyamAIApp(
                    store = store,
                    credentialStore = credentialStore,
                    onSync = { config, onFinished ->
                        lifecycleScope.launch {
                            val result = withContext(Dispatchers.IO) {
                                try {
                                    SupabaseSync.sync(store, config)
                                    Result.success(Unit)
                                } catch (error: Exception) {
                                    Result.failure(error)
                                }
                            }
                            onFinished(result)
                        }
                    }
                )
            }
        }
    }
}
