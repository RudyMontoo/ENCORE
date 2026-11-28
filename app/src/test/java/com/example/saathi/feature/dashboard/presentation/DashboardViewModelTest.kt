package com.example.saathi.feature.dashboard.presentation

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.example.saathi.core.data.event.InMemoryConversationEventRepository
import com.example.saathi.core.domain.model.ElderProfile
import com.example.saathi.core.domain.model.EmergencyContact
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.PrivacySettings
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.domain.profile.ElderProfileRepository
import com.example.saathi.feature.dashboard.data.RepositoryDemoWeekSeeder
import com.example.saathi.feature.dashboard.domain.DemoWeekSeeder
import com.example.saathi.feature.dashboard.domain.NOW
import com.example.saathi.feature.dashboard.domain.SignalCount
import com.example.saathi.feature.dashboard.domain.event
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.TimeZone

private val IST: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
private const val HOUR = 60 * 60 * 1000L

private class FakeProfileRepository : ElderProfileRepository {
    val profile = MutableStateFlow(ElderProfile(elderId = "elder_001", name = "Kamla Devi"))
    override fun observeProfile() = profile
    override suspend fun updatePrivacy(settings: PrivacySettings) = profile.update { it.copy(privacy = settings) }
    override suspend fun updateContacts(contacts: List<EmergencyContact>) = profile.update { it.copy(emergencyContacts = contacts) }
}

private class BlockingSeeder : DemoWeekSeeder {
    val gate = CompletableDeferred<Unit>()
    var calls = 0
    override suspend fun seed(elderId: String, nowMillis: Long) {
        calls++
        gate.await()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val events = InMemoryConversationEventRepository()
    private val profiles = FakeProfileRepository()

    @BeforeEach
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(seeder: DemoWeekSeeder = RepositoryDemoWeekSeeder(events, IST), isDebug: Boolean = true) =
        DashboardViewModel(events, profiles, seeder, isDebug, nowMillis = { NOW }, timeZone = IST)

    @Test
    fun `state shows the profile name and only this elder's events`() = runTest(dispatcher) {
        events.save(event(NOW - HOUR))
        events.save(event(NOW - 2 * HOUR, elderId = "someone_else"))

        val state = viewModel().state.value

        assertThat(state.isLoading).isFalse()
        assertThat(state.elderName).isEqualTo("Kamla Devi")
        assertThat(state.summary.talkCount).isEqualTo(1)
        assertThat(state.summary.checkedInToday).isTrue()
    }

    @Test
    fun `new events and privacy changes update the summary live`() = runTest(dispatcher) {
        val vm = viewModel()
        events.save(event(NOW - HOUR, signals = listOf("pain"), action = EscalationAction.LOGGED))

        assertThat(vm.state.value.summary.concerns).isEqualTo(listOf(SignalCount("pain", 1)))
        assertThat(vm.state.value.summary.alerts.single().snippet).isNotNull()

        profiles.updatePrivacy(PrivacySettings(allowHealthConcernSummary = false, allowTranscriptSnippets = false))

        assertThat(vm.state.value.summary.concerns).isNull()
        assertThat(vm.state.value.summary.alerts.single().snippet).isNull()
    }

    @Test
    fun `demo week fills the dashboard with a HIGH alert and repeated knee pain`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onAction(DashboardAction.OnLoadDemoWeekClick)

        val state = vm.state.value
        assertThat(state.summary.talkCount).isEqualTo(15)
        assertThat(state.summary.checkedInToday).isTrue()
        assertThat(state.summary.topConcern).isEqualTo(SignalCount("pain", 4))
        assertThat(state.summary.missedMedicationCount).isEqualTo(2)
        assertThat(state.summary.alerts.map { it.level }).contains(SafetyLevel.HIGH)
        assertThat(state.showDemoButton).isFalse()
        assertThat(state.isSeeding).isFalse()
    }

    @Test
    fun `demo button ignores taps while seeding`() = runTest(dispatcher) {
        val seeder = BlockingSeeder()
        val vm = viewModel(seeder)

        vm.onAction(DashboardAction.OnLoadDemoWeekClick)
        vm.onAction(DashboardAction.OnLoadDemoWeekClick)

        assertThat(vm.state.value.isSeeding).isTrue()
        assertThat(seeder.calls).isEqualTo(1)
        seeder.gate.complete(Unit)
        assertThat(vm.state.value.isSeeding).isFalse()
    }

    @Test
    fun `release builds hide the demo button`() = runTest(dispatcher) {
        assertThat(viewModel(isDebug = false).state.value.showDemoButton).isFalse()
        assertThat(viewModel(isDebug = true).state.value.showDemoButton).isTrue()
    }

    @Test
    fun `back click sends a navigate back event`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onAction(DashboardAction.OnBackClick)

        assertThat(vm.events.first()).isEqualTo(DashboardEvent.NavigateBack)
    }
}
