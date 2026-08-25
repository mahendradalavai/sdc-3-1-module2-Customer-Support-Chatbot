package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "interaction_logs")
data class InteractionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val sender: String, // USER, BOT, HUMAN_AGENT, SYSTEM
    val messageText: String,
    val detectedIntent: String,
    val confidence: Float,
    val isFallback: Boolean,
    val sentiment: String, // POSITIVE, NEUTRAL, NEGATIVE
    val latencyMs: Long,
    val satisfactionRating: Int? = null, // 1 to 5
    val userFeedbackText: String? = null,
    val resolved: Boolean = true,
    val extractedEntitiesJson: String = "{}"
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey val ticketId: String,
    val customerName: String,
    val userEmail: String,
    val category: String,
    val subject: String,
    val description: String,
    val priority: String, // LOW, MEDIUM, HIGH, CRITICAL
    val status: String, // OPEN, IN_PROGRESS, RESOLVED
    val createdAt: Long = System.currentTimeMillis(),
    val agentAssigned: String,
    val resolutionNotes: String? = null
)

@Entity(tableName = "faq_items")
data class FAQEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val question: String,
    val answer: String,
    val matchedIntent: String,
    val keywords: String
)
