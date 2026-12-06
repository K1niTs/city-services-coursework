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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.course.cityservices.domain.RequestSubmissionSource
import ru.course.cityservices.domain.RequestSubmissionResult
import ru.course.cityservices.model.ServiceItem

@Composable
fun ServiceDetailScreen(
    service: ServiceItem,
    submission: RequestSubmissionSource,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var comment by rememberSaveable(service.id) { mutableStateOf(value = "") }
    var address by rememberSaveable(service.id) { mutableStateOf(value = "") }
    var error by remember { mutableStateOf<String?>(value = null) }
    var commentError by remember { mutableStateOf<String?>(value = null) }
    var addressError by remember { mutableStateOf<String?>(value = null) }
    var sending by remember { mutableStateOf(value = false) }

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
            value = comment,
            onValueChange = { value -> comment = value; commentError = null },
            isError = commentError != null,
            supportingText = commentError?.let { message -> { Text(message) } },
            label = {
                Text(text = "Комментарий")
            },
            minLines = 3
        )
        Spacer(modifier = Modifier.height(height = 12.dp))
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = address,
            onValueChange = { value -> address = value; addressError = null },
            isError = addressError != null,
            supportingText = addressError?.let { message -> { Text(message) } },
            label = {
                Text(text = "Адрес (улица, дом)")
            },
            singleLine = true
        )
        Spacer(modifier = Modifier.height(height = 12.dp))

        error?.let { text ->
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(height = 12.dp))
        }

        Row {
            OutlinedButton(
                onClick = onBack,
                enabled = !sending
            ) {
                Text(text = "Назад")
            }
            Spacer(modifier = Modifier.width(width = 8.dp))
            Button(
                onClick = {
                    sending = true
                    error = null
                    commentError = null
                    addressError = null

                    scope.launch {
                        try {
                            val result = submission.submitRequest(
                                serviceId = service.id,
                                comment = comment,
                                address = address,
                            )
                            when (result) {
                                RequestSubmissionResult.Created -> onCreated()
                                is RequestSubmissionResult.Invalid -> {
                                    commentError = result.commentError
                                    addressError = result.addressError
                                }
                                RequestSubmissionResult.Unconfirmed -> error = "Ответ не получен. Заявка сохранена на устройстве; проверьте историю перед повторной отправкой."
                            }
                        } catch (exception: CancellationException) {
                            throw exception
                        } catch (exception: Exception) {
                            error = "Не удалось завершить создание заявки. Проверьте историю заявок."
                        } finally {
                            sending = false
                        }
                    }
                },
                enabled = !sending
            ) {
                Text(text = if (sending) "Отправка…" else "Создать заявку")
            }
        }
    }
}
