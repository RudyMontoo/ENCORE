package com.example.saathi.feature.escalation.data

import com.example.saathi.core.domain.Result
import com.example.saathi.core.domain.escalation.Escalator
import com.example.saathi.core.domain.model.ConversationEvent
import com.example.saathi.core.domain.model.ElderProfile
import com.example.saathi.core.domain.model.EmergencyContact
import com.example.saathi.core.domain.model.EscalationAction
import com.example.saathi.core.domain.model.SafetyLevel
import com.example.saathi.core.domain.profile.ElderProfileRepository
import com.example.saathi.feature.escalation.domain.AlertNotifier
import com.example.saathi.feature.escalation.domain.EscalationMessageFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TieredEscalator(
    private val alertNotifier: AlertNotifier,
    private val profileRepository: ElderProfileRepository,
    private val messageFactory: EscalationMessageFactory,
    private val clock: () -> Long = System::currentTimeMillis
) : Escalator {
    private val mutex = Mutex()
    private val cooldowns = mutableMapOf<Pair<String, String>, CooldownEntry>()

    override suspend fun onEvent(event: ConversationEvent): EscalationAction {
        val action = when (event.safety.level) {
            SafetyLevel.LOW -> return EscalationAction.NONE
            SafetyLevel.MEDIUM -> return EscalationAction.LOGGED
            SafetyLevel.HIGH -> EscalationAction.FAMILY_ALERT_SENT
            SafetyLevel.CRITICAL -> EscalationAction.EMERGENCY_GUIDANCE_GIVEN
        }
        val signals = event.safety.signals.ifEmpty { listOf("unknown") }
        return mutex.withLock {
            val previous = signals.firstNotNullOfOrNull { signal ->
                cooldowns[event.elderId to signal]?.takeIf { clock() - it.timestampMillis < COOLDOWN_MILLIS }?.action
            }
            if (previous != null) return@withLock previous
            val profile = try {
                profileRepository.observeProfile().first()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                return@withLock EscalationAction.NONE
            }
            val contact = profile.emergencyContacts.minByOrNull(EmergencyContact::priority)
            val alert = messageFactory.eventAlert(event, profile, contact)
            when (alertNotifier.send(alert)) {
                is Result.Success -> {
                    val timestamp = clock()
                    signals.forEach { signal -> cooldowns[event.elderId to signal] = CooldownEntry(timestamp, action) }
                    action
                }
                is Result.Error -> EscalationAction.NONE
            }
        }
    }

    override suspend fun onNoResponse(elderId: String) {
        val profile = try {
            profileRepository.observeProfile().first()
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            return
        }
        val contact = profile.emergencyContacts.minByOrNull(EmergencyContact::priority)
        alertNotifier.send(messageFactory.checkInAlert(elderId, profile, contact, clock()))
    }

    private data class CooldownEntry(val timestampMillis: Long, val action: EscalationAction)

    private companion object {
        const val COOLDOWN_MILLIS = 10 * 60 * 1000L
    }
}
