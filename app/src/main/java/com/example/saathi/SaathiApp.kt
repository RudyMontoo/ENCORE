package com.example.saathi

import android.app.Application
import com.example.saathi.core.data.di.coreModule
import com.example.saathi.feature.conversation.di.conversationModule
import com.example.saathi.feature.dashboard.di.dashboardModule
import com.example.saathi.feature.escalation.di.escalationModule
import com.example.saathi.feature.privacy.di.privacyModule
import com.example.saathi.feature.safety.di.safetyModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class SaathiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@SaathiApp)
            modules(coreModule, conversationModule, safetyModule, escalationModule, dashboardModule, privacyModule)
        }
    }
}
