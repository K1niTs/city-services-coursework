package ru.course.cityservices.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.data.CatalogRepository
import ru.course.cityservices.model.ServiceResponse
import ru.course.cityservices.ui.component.ServiceCard

@Composable
fun ServicesScreen(
    catalog: CatalogRepository,
    username: String,
    unreadCount: Int,
    syncError: String?,
    onOpen: (ServiceResponse) -> Unit,
    onRequests: () -> Unit,
    onNotifications: () -> Unit,
    onLogout: () -> Unit
) {
    val factory = remember(catalog) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == ServicesViewModel::class.java)
                return ServicesViewModel(catalog) as T
            }
        }
    }
    val viewModel: ServicesViewModel = viewModel(factory = factory)

    LaunchedEffect(viewModel) {
        viewModel.load()
    }

    val state = viewModel.state
    val services = state.services

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(all = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(
                    text = "Здравствуйте, $username",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = "Каталог городских услуг",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onLogout) {
                Text(text = "Выйти")
            }
        }

        Spacer(modifier = Modifier.height(height = 12.dp))
        Row {
            Button(
                modifier = Modifier.weight(weight = 1f),
                onClick = onRequests,
            ) {
                Text(text = "Мои заявки")
            }
            Spacer(modifier = Modifier.width(width = 8.dp))
            Button(
                modifier = Modifier.weight(weight = 1f),
                onClick = onNotifications,
            ) {
                Text(text = if (unreadCount > 0) "Уведомления ($unreadCount)" else "Уведомления")
            }
        }

        (state.error ?: syncError)?.let { message ->
            Spacer(modifier = Modifier.height(height = 8.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(modifier = Modifier.height(height = 12.dp))

        when {
            state.loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            services.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Каталог пуст. Проверьте соединение.")
                }
            }

            else -> {
                LazyColumn(modifier = Modifier.weight(weight = 1f)) {
                    items(items = services, key = { it.id }) { service ->
                        ServiceCard(
                            modifier = Modifier.padding(vertical = 6.dp),
                            service = service,
                            onOpen = {
                                viewModel.recordServiceOpened(service.id)

                                onOpen(service)
                            },
                        )
                    }
                }
            }
        }
    }
}
