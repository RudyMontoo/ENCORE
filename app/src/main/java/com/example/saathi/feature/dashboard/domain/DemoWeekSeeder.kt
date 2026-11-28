package com.example.saathi.feature.dashboard.domain

// Debug-only: fills the event store with a realistic week so the dashboard can be shown before real data exists.
interface DemoWeekSeeder {
    suspend fun seed(elderId: String, nowMillis: Long)
}
