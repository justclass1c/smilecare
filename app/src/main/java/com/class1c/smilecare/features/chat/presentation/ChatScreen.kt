package com.class1c.smilecare.features.chat.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.class1c.smilecare.ui.components.NoticeCard
import com.class1c.smilecare.ui.components.PrimaryButton
import com.class1c.smilecare.ui.components.SmileCard
import com.class1c.smilecare.ui.components.SmileScreen
import com.class1c.smilecare.ui.components.SmileTextField
import com.class1c.smilecare.ui.components.StatusTone

@Composable
fun ChatScreen(
    state: ChatUIState,
    event: (ChatEvent) -> Unit,
    onServiceClick: (String) -> Unit,
    onBackClick: () -> Unit = {},
) {
    val scrollState = rememberScrollState()

    SmileScreen(
        title = "Smile assistant",
        onBackClick = onBackClick,
    ) {
        NoticeCard(
            text = "AI suggestions are guidance, not medical advice. See a dentist for pain or emergencies.",
            tone = StatusTone.INFO,
        )

        state.error?.let { error ->
            NoticeCard(text = error, tone = StatusTone.DANGER)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.messages.forEach { message ->
                SmileCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (message.role == ChatRole.USER) "You" else "Smile assistant",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    message.suggestedServices.forEach { service ->
                        SmileCard(onClick = { onServiceClick(service.serviceID) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(service.serviceName, style = MaterialTheme.typography.titleSmall)
                                Text("RM %.2f".format(service.price), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        SmileTextField(
            label = "Ask about a service",
            value = state.input,
            onValueChange = { event(ChatEvent.UpdateInput(it)) },
            placeholder = "e.g. I need help with a toothache",
            readOnly = state.isSending,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = if (state.isSending) "Sending…" else "Send",
                onClick = { event(ChatEvent.Send) },
                leadingIcon = Icons.Filled.Send,
                enabled = !state.isSending && state.input.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
    }

    LaunchedEffect(state.messages.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }
}
