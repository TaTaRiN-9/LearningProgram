package ru.polytech.mediachat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.polytech.mediachat.ui.MediaChat

class MainActivity : ComponentActivity() {
    private val viewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state = viewModel.state.collectAsStateWithLifecycle().value
            MediaChat(
                state = state,
                openChat = viewModel::openChat,
                closeChat = viewModel::closeChat,
                reloadChats = viewModel::loadChats,
                sendText = viewModel::sendText
            )
        }
    }
}
