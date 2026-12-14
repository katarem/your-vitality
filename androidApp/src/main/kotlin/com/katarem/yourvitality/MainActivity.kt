package com.katarem.yourvitality

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.katarem.yourvitality.data.reminder.ReminderIntents

class MainActivity : ComponentActivity() {
    /** Incremented each time a reminder notification is tapped while the activity is already open. */
    private var openHomeRequests by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A fresh launch, including one from a reminder, already starts on Home.
        setContent { App(openHomeRequests = openHomeRequests) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ReminderIntents.ACTION_OPEN_HOME) {
            setIntent(intent)
            openHomeRequests++
        }
    }
}
