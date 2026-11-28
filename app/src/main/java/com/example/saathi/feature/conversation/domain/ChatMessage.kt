package com.example.saathi.feature.conversation.domain

enum class Speaker { ELDER, SAATHI }

// One line of the live chat; kept only in memory for the current session.
data class ChatMessage(val speaker: Speaker, val text: String)
