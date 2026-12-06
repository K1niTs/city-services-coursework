package ru.course.cityservices.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.course.cityservices.domain.RequestSubmissionSource
import ru.course.cityservices.model.ServiceItem

@Composable
fun ServiceDetailScreen(
    service: ServiceItem,
    formGeneration: Long,
    submission: RequestSubmissionSource,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {
    val factory = remember(submission) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == ServiceDetailViewModel::class.java)
                return ServiceDetailViewModel(submission) as T
            }
        }
    }
    val viewModel: ServiceDetailViewModel = viewModel(factory = factory)
    LaunchedEffect(viewModel, formGeneration) { viewModel.prepare(formGeneration) }
    val state = viewModel.state
    LaunchedEffect(state.created, formGeneration) {
        if (viewModel.isCurrentForm(formGeneration) && viewModel.state.created) onCreated()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(all = 20.dp)
    ) {
        Text(
            text = service.title,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = service.category,
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(modifier = Modifier.height(height = 8.dp))
        Text(text = service.description)
        Spacer(modifier = Modifier.height(height = 20.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.comment,
            onValueChange = viewModel::changeComment,
            enabled = !state.sending,
            isError = state.commentError != null,
            supportingText = state.commentError?.let { message -> { Text(message) } },
            label = {
                Text(text = "Комментарий")
            },
            minLines = 3
        )
        Spacer(modifier = Modifier.height(height = 12.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.address,
            onValueChange = viewModel::changeAddress,
            enabled = !state.sending,
            isError = state.addressError != null,
            supportingText = state.addressError?.let { message -> { Text(message) } },
            label = {
                Text(text = "Адрес (улица, дом)")
            },
            singleLine = true
        )
        Spacer(modifier = Modifier.height(height = 12.dp))

        state.error?.let { text ->
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(height = 12.dp))
        }

        Row {
            OutlinedButton(
                onClick = onBack,
                enabled = !state.sending
            ) {
                Text(text = "Назад")
            }
            Spacer(modifier = Modifier.width(width = 8.dp))
            Button(
                onClick = { viewModel.submit(service.id) },
                enabled = !state.sending && !state.created
            ) {
                Text(text = if (state.sending) "Отправка…" else "Создать заявку")
            }
        }
    }
}
