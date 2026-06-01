package io.github.amedeoalf.konclient

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.SecureTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Preview
@Composable
fun LoginScreen(conn: ServerConnection? = null) {
    val username = rememberTextFieldState()
    val password = rememberTextFieldState()
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeContentPadding(),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TextField(username, label = { Text("Username") })
            SecureTextField(password, label = { Text("Password") })
            Button(
                conn?.let { conn ->
                    {
                        conn.auth(username.text, password.text)
                    }
                } ?: {}
            ) {
                Text("Accedi")
            }
        }
    }
}