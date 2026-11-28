package com.example.saathi.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.saathi.core.domain.event.ConversationEventRepository
import com.example.saathi.core.domain.profile.ElderProfileRepository
import com.example.saathi.feature.dashboard.domain.DemoWeekSeeder
import com.example.saathi.feature.dashboard.domain.summarizeWeek
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    eventRepository: ConversationEventRepository,
    profileRepository: ElderProfileRepository,
    private val demoWeekSeeder: DemoWeekSeeder,
    isDebug: Boolean,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val timeZone: TimeZone = TimeZone.getDefault()
) : ViewModel() {

    private val _state = MutableStateFlow(DashboardState(showDemoButton = isDebug))
    val state = _state.asStateFlow()

    private val _events = Channel<DashboardEvent>()
    val events = _events.receiveAsFlow()

    private var elderId: String? = null

    init {
        // The elder id comes from the profile, so the dashboard never imports the privacy feature.
        profileRepository.observeProfile()
            .flatMapLatest { profile -> eventRepository.observeEvents(profile.elderId).map { profile to it } }
            .onEach { (profile, events) ->
                elderId = profile.elderId
                _state.update {
                    it.copy(
                        isLoading = false,
                        elderName = profile.name,
                        summary = summarizeWeek(events, profile.privacy, nowMillis(), timeZone)
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.OnBackClick -> viewModelScope.launch { _events.send(DashboardEvent.NavigateBack) }
            DashboardAction.OnLoadDemoWeekClick -> loadDemoWeek()
        }
    }

    private fun loadDemoWeek() {
        val id = elderId ?: return
        if (_state.value.isSeeding) return
        _state.update { it.copy(isSeeding = true) }
        viewModelScope.launch {
            try {
                demoWeekSeeder.seed(id, nowMillis())
                _state.update { it.copy(showDemoButton = false) } // One demo week is enough; a second would double every count.
            } finally {
                _state.update { it.copy(isSeeding = false) }
            }
        }
    }
}
