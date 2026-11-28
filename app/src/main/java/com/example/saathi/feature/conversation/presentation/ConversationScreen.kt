package com.example.saathi.feature.conversation.presentation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.saathi.R
import com.example.saathi.core.designsystem.theme.SaathiTheme
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.presentation.ObserveAsEvents
import com.example.saathi.core.presentation.UiText
import com.example.saathi.feature.conversation.presentation.components.AgentStepsPanel
import com.example.saathi.feature.conversation.presentation.components.AlertBanner
import com.example.saathi.feature.conversation.presentation.components.MessageBanner
import com.example.saathi.feature.conversation.presentation.components.MicButton
import org.koin.androidx.compose.koinViewModel

@Composable
fun ConversationRoot(
    onOpenDashboard: () -> Unit,
    onOpenPrivacy: () -> Unit,
    viewModel: ConversationViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val requestMic = rememberMicPermissionRequest { granted ->
        viewModel.onAction(ConversationAction.OnMicPermissionResult(granted))
    }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            ConversationUiEvent.RequestMicPermission -> requestMic()
            ConversationUiEvent.OpenDashboard -> onOpenDashboard()
            ConversationUiEvent.OpenPrivacy -> onOpenPrivacy()
        }
    }
    // Leaving the screen stops the mic and voice so Saathi never listens in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onAction(ConversationAction.OnScreenStopped) }
    ConversationScreen(state = state, onAction = viewModel::onAction)
}

@Composable
fun ConversationScreen(
    state: ConversationState,
    onAction: (ConversationAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(color = MaterialTheme.colorScheme.background, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ConversationTopBar(
                onFamilyClick = { onAction(ConversationAction.OnFamilyClick) },
                onPrivacyClick = { onAction(ConversationAction.OnPrivacyClick) }
            )
            state.alert?.let { AlertBanner(it, onDismiss = { onAction(ConversationAction.OnDismissAlert) }) }
            if (state.checkInSent) MessageBanner(stringResource(R.string.check_in_sent))
            state.error?.let {
                MessageBanner(
                    text = it.asString(),
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                    onDismiss = { onAction(ConversationAction.OnDismissError) }
                )
            }
            DialogueArea(state = state, modifier = Modifier.weight(1f))
            MicButton(
                status = state.status,
                hasStarted = state.hasStarted,
                onClick = { onAction(ConversationAction.OnMicClick) }
            )
            Text(
                text = stringResource(state.statusLabel()),
                fontSize = 22.sp,
                lineHeight = 30.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            AgentStepsPanel(state.steps)
        }
    }
}

@Composable
private fun ConversationTopBar(onFamilyClick: () -> Unit, onPrivacyClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.conversation_title), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.conversation_ai_disclosure),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onFamilyClick, modifier = Modifier.heightIn(min = 56.dp)) {
            Text(stringResource(R.string.conversation_family), fontSize = 20.sp)
        }
        TextButton(onClick = onPrivacyClick, modifier = Modifier.heightIn(min = 56.dp)) {
            Text(stringResource(R.string.conversation_privacy), fontSize = 20.sp)
        }
    }
}

// Saathi's latest line in large type, centred in the free space, with what the elder said below it.
@Composable
private fun DialogueArea(state: ConversationState, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DialogueText(state)
        }
    }
}

@Composable
private fun DialogueText(state: ConversationState) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = state.saathiLine.ifBlank { stringResource(R.string.conversation_welcome) },
            fontSize = 30.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        val elderText = when {
            state.partialTranscript.isNotBlank() -> stringResource(R.string.conversation_hearing, state.partialTranscript)
            state.elderLine.isNotBlank() -> stringResource(R.string.conversation_you_said, state.elderLine)
            else -> null
        }
        elderText?.let {
            Text(
                text = it,
                fontSize = 22.sp,
                lineHeight = 30.sp,
                fontStyle = if (state.partialTranscript.isNotBlank()) FontStyle.Italic else FontStyle.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun ConversationState.statusLabel(): Int = when {
    !hasStarted -> R.string.status_start
    status == VoiceStatus.LISTENING -> R.string.status_listening
    status == VoiceStatus.THINKING -> R.string.status_thinking
    status == VoiceStatus.SPEAKING -> R.string.status_speaking
    else -> R.string.status_idle
}

// Asks for RECORD_AUDIO only when needed; reports true at once if it was already granted.
@Composable
private fun rememberMicPermissionRequest(onResult: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        currentOnResult(granted)
    }
    return remember(context, launcher) {
        {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) currentOnResult(true) else launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}

private val previewSteps = listOf(
    AgentStepUi(StepKind.HEARD, StepStatus.DONE),
    AgentStepUi(StepKind.SAFETY, StepStatus.DONE, UiText.Resource(R.string.safety_low)),
    AgentStepUi(StepKind.ALERT, StepStatus.SKIPPED, UiText.Resource(R.string.step_not_needed)),
    AgentStepUi(StepKind.REPLY, StepStatus.DONE, UiText.Resource(R.string.source_primary))
)

private val previewTalking = ConversationState(
    elderName = "Kamla Devi",
    hasStarted = true,
    saathiLine = "Kamla जी, यह सुनकर अच्छा लगा। आज खाने में क्या बनाया?",
    elderLine = "आज थोड़ा अकेला महसूस हो रहा है",
    steps = previewSteps
)

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun ConversationWelcomePreview() {
    SaathiTheme(dynamicColor = false) { ConversationScreen(ConversationState(elderName = "Kamla Devi"), onAction = {}) }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun ConversationListeningPreview() {
    SaathiTheme(dynamicColor = false) {
        ConversationScreen(previewTalking.copy(status = VoiceStatus.LISTENING, partialTranscript = "आज मैंने खिचड़ी"), onAction = {})
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun ConversationThinkingPreview() {
    SaathiTheme(dynamicColor = false) {
        ConversationScreen(
            previewTalking.copy(
                status = VoiceStatus.THINKING,
                steps = listOf(AgentStepUi(StepKind.HEARD, StepStatus.DONE), AgentStepUi(StepKind.SAFETY, StepStatus.RUNNING))
            ),
            onAction = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun ConversationSpeakingPreview() {
    SaathiTheme(dynamicColor = false) { ConversationScreen(previewTalking.copy(status = VoiceStatus.SPEAKING), onAction = {}) }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ConversationEmergencyPreview() {
    SaathiTheme(dynamicColor = false) {
        ConversationScreen(
            previewTalking.copy(
                status = VoiceStatus.SPEAKING,
                elderLine = "बस थोड़ा चक्कर आ रहा है",
                saathiLine = "Kamla जी, घबराइए मत, मैं आपके साथ हूँ। क्या अभी आपके पास कोई है? मैं Rahul को तुरंत खबर कर रही हूँ।",
                alert = AlertUi(SafetyLevel.HIGH, "Possible dizziness reported", "Rahul", AlertStatus.SENT),
                steps = listOf(
                    AgentStepUi(StepKind.HEARD, StepStatus.DONE),
                    AgentStepUi(StepKind.SAFETY, StepStatus.DONE, UiText.Resource(R.string.safety_high)),
                    AgentStepUi(StepKind.ALERT, StepStatus.DONE),
                    AgentStepUi(StepKind.REPLY, StepStatus.DONE, UiText.Resource(R.string.source_scripted))
                )
            ),
            onAction = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun ConversationErrorPreview() {
    SaathiTheme(dynamicColor = false) {
        ConversationScreen(
            previewTalking.copy(
                error = UiText.Resource(R.string.error_ai_no_internet),
                steps = listOf(
                    AgentStepUi(StepKind.HEARD, StepStatus.DONE),
                    AgentStepUi(StepKind.SAFETY, StepStatus.DONE, UiText.Resource(R.string.safety_low)),
                    AgentStepUi(StepKind.REPLY, StepStatus.FAILED)
                )
            ),
            onAction = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 820)
@Composable
private fun ConversationCheckInPreview() {
    SaathiTheme(dynamicColor = false) {
        ConversationScreen(
            previewTalking.copy(
                checkInSent = true,
                saathiLine = "Kamla जी, मैं आपकी आवाज़ का इंतज़ार कर रही हूँ। अगर आप ठीक हैं तो बस हाँ बोल दीजिए।",
                elderLine = "",
                steps = listOf(AgentStepUi(StepKind.CHECK_IN, StepStatus.DONE))
            ),
            onAction = {}
        )
    }
}
