package io.github.amedeoalf.konclient

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.amedeoalf.konclient.ui.theme.KonClientTheme
import java.net.InetSocketAddress

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val conn = ServerConnection(InetSocketAddress("192.168.188.26", 18854))
        conn.handshake()
        setContent {
            KonClientTheme {
                LoginScreen(conn)
            }
        }
    }
}