package ru.course.cityservices.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.domain.LoginSource

@Composable
fun LoginScreen(source: LoginSource, onLoggedIn: () -> Unit) {
    val factory = remember(source) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == LoginViewModel::class.java)
                return LoginViewModel(source) as T
            }
        }
    }
    val viewModel: LoginViewModel = viewModel(factory = factory)

    var username by remember { mutableStateOf(value = "") }
    var password by remember { mutableStateOf(value = "") }
    val state = viewModel.state

    LaunchedEffect(state.authenticated) {
        if (state.authenticated) {
            viewModel.consumeAuthentication()
            onLoggedIn()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(all = 24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Городские услуги",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Личный кабинет жителя",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(height = 24.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = username,
            onValueChange = { text -> username = text },
            label = {
                Text(text = "Имя пользователя")
            },
            singleLine = true
        )
        Spacer(modifier = Modifier.height(height = 8.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = password,
            onValueChange = { text -> password = text },
            label = {
                Text(text = "Пароль")
            },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(height = 16.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                viewModel.login(username = username, password = password)
            },
            enabled = !state.loading,
        ) {
            if (state.loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(size = 18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(width = 8.dp))
            }
            Text(text = if (state.loading) "Выполняется вход…" else "Войти")
        }

        state.error?.let { text ->
            Spacer(modifier = Modifier.height(height = 8.dp))
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(modifier = Modifier.height(height = 24.dp))
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                username = "RUT"
                password = "RUT"
            },
        ) {
            Text(text = "Заполнить демо-доступ")
        }
        Spacer(modifier = Modifier.height(height = 8.dp))
        Text(
            text = "Демо-доступ: RUT / RUT",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
