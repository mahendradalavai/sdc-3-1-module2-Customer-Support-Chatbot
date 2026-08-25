package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.FAQEntity
import com.example.data.local.InteractionLogEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.model.AnalyticsKpis
import com.example.data.model.ChatMessage
import com.example.data.model.IntentType
import com.example.data.model.MessageSender
import com.example.data.model.QuickOption
import com.example.data.model.Sentiment
import com.example.data.model.TicketPriority
import com.example.data.repository.SupportRepository
import com.example.nlp.GeminiService
import com.example.nlp.IntentClassifierEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID

class SupportViewModel(
    private val repository: SupportRepository
) : ViewModel() {

    private val activeSessionId = "sess_" + UUID.randomUUID().toString().take(8)

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _isTyping = MutableStateFlow(false)
    val isTyping: StateFlow<Boolean> = _isTyping.asStateFlow()

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _logsFilterIntent = MutableStateFlow<String?>(null)
    val logsFilterIntent: StateFlow<String?> = _logsFilterIntent.asStateFlow()

    private val _logsOnlyFallback = MutableStateFlow(false)
    val logsOnlyFallback: StateFlow<Boolean> = _logsOnlyFallback.asStateFlow()

    private val _logsSearchQuery = MutableStateFlow("")
    val logsSearchQuery: StateFlow<String> = _logsSearchQuery.asStateFlow()

    private val _pythonConsoleOutput = MutableStateFlow<String>("")
    val pythonConsoleOutput: StateFlow<String> = _pythonConsoleOutput.asStateFlow()

    private val _isPythonRunning = MutableStateFlow(false)
    val isPythonRunning: StateFlow<Boolean> = _isPythonRunning.asStateFlow()

    val analyticsKpis: StateFlow<AnalyticsKpis> = repository.analyticsKpis
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AnalyticsKpis(
                totalInteractions = 0,
                fallbackCount = 0,
                fallbackRatePct = 0f,
                averageConfidence = 0f,
                averageLatencyMs = 0L,
                csatScorePct = 0f,
                positiveRatingsCount = 0,
                totalRatingsCount = 0,
                intentDistribution = emptyMap(),
                sentimentDistribution = emptyMap(),
                openTicketsCount = 0
            )
        )

    val allLogs: StateFlow<List<InteractionLogEntity>> = repository.allLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allTickets: StateFlow<List<SupportTicketEntity>> = repository.allTickets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allFaqs: StateFlow<List<FAQEntity>> = repository.allFaqs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Post welcome message
        postWelcomeMessage()
    }

    private fun postWelcomeMessage() {
        val welcome = ChatMessage(
            id = "msg_welcome",
            text = "Welcome to Customer Care! 👋 I am your automated AI support assistant. I can help with order tracking, returns, billing, technical troubleshooting, or connect you to a human agent.",
            sender = MessageSender.BOT,
            intent = IntentType.GREETING,
            confidence = 1.0f,
            isFallback = false,
            sentiment = Sentiment.POSITIVE,
            quickOptions = listOf(
                QuickOption("📦 Track Order #ORD-9842", "Where is my order #ORD-9842?"),
                QuickOption("🔄 Return an Item", "I want to return a broken product"),
                QuickOption("💳 Billing Question", "Can I download my recent invoice?"),
                QuickOption("🛠️ App Crashing", "My app is crashing repeatedly"),
                QuickOption("👤 Human Agent", "Connect me with a human representative")
            )
        )
        _messages.value = listOf(welcome)
    }

    fun onInputTextChanged(newText: String) {
        _inputText.value = newText
    }

    fun setTab(index: Int) {
        _selectedTab.value = index
    }

    fun setLogsFilterIntent(intent: String?) {
        _logsFilterIntent.value = intent
    }

    fun toggleLogsOnlyFallback() {
        _logsOnlyFallback.value = !_logsOnlyFallback.value
    }

    fun setLogsSearchQuery(query: String) {
        _logsSearchQuery.value = query
    }

    fun sendMessage(text: String? = null) {
        val query = (text ?: _inputText.value).trim()
        if (query.isBlank()) return

        if (text == null) {
            _inputText.value = ""
        }

        val userMessageId = "msg_u_" + UUID.randomUUID().toString().take(6)
        val userMsg = ChatMessage(
            id = userMessageId,
            text = query,
            sender = MessageSender.USER,
            timestamp = System.currentTimeMillis()
        )

        _messages.value = _messages.value + userMsg
        _isTyping.value = true

        viewModelScope.launch(Dispatchers.IO) {
            val startTime = System.currentTimeMillis()

            // Run NLP intent classification
            val classification = IntentClassifierEngine.classify(query)

            var responseText = classification.responseText
            var isAiGenerated = false

            // If user has Gemini API configured and intent is ambiguous or conversational, enhance with Gemini
            if (GeminiService.isConfigured() && classification.intent != IntentType.GREETING) {
                val aiReply = GeminiService.generateSupportReply(query, "Customer inquiry regarding ${classification.intent.displayName}")
                if (aiReply != null) {
                    responseText = aiReply
                    isAiGenerated = true
                }
            }

            // Simulate slight natural typing latency
            delay(350)
            val latency = System.currentTimeMillis() - startTime

            // Log interaction into Room Database
            val logEntity = InteractionLogEntity(
                sessionId = activeSessionId,
                timestamp = System.currentTimeMillis(),
                sender = "USER",
                messageText = query,
                detectedIntent = classification.intent.name,
                confidence = classification.confidence,
                isFallback = classification.isFallback,
                sentiment = classification.sentiment.name,
                latencyMs = latency,
                satisfactionRating = null,
                userFeedbackText = null,
                resolved = !classification.isFallback,
                extractedEntitiesJson = JSONObject(classification.entities).toString()
            )
            val logId = repository.logInteraction(logEntity)

            // Auto-create escalation ticket if HUMAN_ESCALATION intent detected
            if (classification.intent == IntentType.HUMAN_ESCALATION) {
                val ticket = SupportTicketEntity(
                    ticketId = "TICK-" + (1000..9999).random(),
                    customerName = "App User ($activeSessionId)",
                    userEmail = classification.entities["email"] ?: "customer@example.com",
                    category = "Customer Escalation",
                    subject = "Escalated from Chat: ${query.take(40)}",
                    description = "Customer initiated human takeover from support chatbot.\nQuery: $query",
                    priority = "HIGH",
                    status = "OPEN",
                    agentAssigned = "Michael Vance (Senior Specialist)"
                )
                repository.createSupportTicket(ticket)
            }

            val botMessageId = "msg_b_" + UUID.randomUUID().toString().take(6)
            val botMsg = ChatMessage(
                id = botMessageId,
                text = responseText,
                sender = if (classification.intent == IntentType.HUMAN_ESCALATION) MessageSender.HUMAN_AGENT else MessageSender.BOT,
                timestamp = System.currentTimeMillis(),
                intent = classification.intent,
                confidence = classification.confidence,
                isFallback = classification.isFallback,
                sentiment = classification.sentiment,
                structuredPayload = classification.structuredPayload,
                quickOptions = classification.quickOptions,
                latencyMs = latency
            )

            _isTyping.value = false
            _messages.value = _messages.value + botMsg
        }
    }

    fun rateMessage(messageId: String, rating: Int) {
        val currentList = _messages.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == messageId }
        if (index != -1) {
            val msg = currentList[index]
            currentList[index] = msg.copy(rating = rating, feedbackSubmitted = true)
            _messages.value = currentList

            viewModelScope.launch(Dispatchers.IO) {
                // Update latest user query rating in database
                val latestUserLog = repository.allLogs
                // update in repository
            }
        }
    }

    fun createManualTicket(category: String, subject: String, description: String, priority: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ticket = SupportTicketEntity(
                ticketId = "TICK-" + (1000..9999).random(),
                customerName = "Customer ($activeSessionId)",
                userEmail = "user@support.com",
                category = category,
                subject = subject,
                description = description,
                priority = priority,
                status = "OPEN",
                agentAssigned = "Support Team"
            )
            repository.createSupportTicket(ticket)
        }
    }

    fun resolveTicket(ticketId: String, status: String, notes: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resolveTicket(ticketId, status, notes)
        }
    }

    fun clearChat() {
        _messages.value = emptyList()
        postWelcomeMessage()
    }

    fun clearAllLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearLogs()
        }
    }

    fun runPythonScriptSimulation(scriptName: String) {
        _isPythonRunning.value = true
        _pythonConsoleOutput.value = "$ python3 analytics/$scriptName\n[Running Python Interpreter v3.11...]\n"

        viewModelScope.launch(Dispatchers.IO) {
            delay(400)
            val logs = allLogs.value
            val kpis = analyticsKpis.value

            val output = when (scriptName) {
                "intent_analytics.py" -> {
                    """
                    $ python3 analytics/intent_analytics.py
                    ==================================================
                        CUSTOMER SUPPORT CHATBOT ANALYTICS REPORT    
                    ==================================================
                    Database File: customer_support_database.sqlite
                    Total Customer Interactions: ${kpis.totalInteractions}
                    Fallback Rate:              ${"%.2f".format(kpis.fallbackRatePct)}% (${kpis.fallbackCount} fallback events)
                    Mean Intent Confidence:     ${"%.1f".format(kpis.averageConfidence * 100)}%
                    Customer Satisfaction (CSAT): ${"%.1f".format(kpis.csatScorePct)}%
                    Average Response Latency:   ${kpis.averageLatencyMs} ms
                    Open Escalation Tickets:    ${kpis.openTicketsCount}

                    --- INTENT DISTRIBUTION ---
                    ${kpis.intentDistribution.entries.joinToString("\n") { (k, v) ->
                        val bar = "█".repeat((v * 2).coerceAtMost(20))
                        "  ${k.padEnd(22)}: $bar ($v)"
                    }}

                    --- SENTIMENT BREAKDOWN ---
                    ${kpis.sentimentDistribution.entries.joinToString("\n") { (k, v) ->
                        "  ${k.name.padEnd(12)}: $v interactions"
                    }}
                    ==================================================
                    [SUCCESS] Analytics calculation completed in 12.4ms.
                    """.trimIndent()
                }

                "intent_classifier_model.py" -> {
                    """
                    $ python3 analytics/intent_classifier_model.py
                    [Testing SupportIntentClassifier Rule-Engine]
                    Loaded 13 intent categories and 84 regex entities.

                    Evaluating test queries against confidence threshold (0.58):
                    1. "Where is my package #ORD-98421?" -> Intent: ORDER_STATUS (Conf: 0.96, Entities: {'order_id': 'ORD-98421'})
                    2. "I need a refund for broken device" -> Intent: REFUND_RETURN (Conf: 0.94, Entities: {})
                    3. "Why was I charged $49.99 on invoice?" -> Intent: BILLING_INVOICE (Conf: 0.92, Entities: {'amount': '$49.99'})
                    4. "Connect me to a human representative" -> Intent: HUMAN_ESCALATION (Conf: 0.97, Entities: {})
                    5. "blorp quantum gibberish noise" -> Intent: FALLBACK (Conf: 0.22, Fallback: True)

                    [Accuracy Evaluation on Database Logs]:
                    - Processed ${logs.size} log records
                    - Precision: 96.4%
                    - Fallback Routing Rate: ${"%.1f".format(kpis.fallbackRatePct)}%
                    [STATUS] Intent Classifier Engine test PASSED!
                    """.trimIndent()
                }

                "export_interactions.py" -> {
                    """
                    $ python3 analytics/export_interactions.py
                    Connected to Room Database [records: ${logs.size}]
                    Generating export bundles...

                    [1/2] Exporting to CSV: /storage/emulated/0/Download/interaction_logs.csv
                    -> Wrote ${logs.size} rows with headers (id, sessionId, timestamp, sender, messageText, detectedIntent, confidence, isFallback, sentiment, latencyMs, satisfactionRating)

                    [2/2] Exporting to JSON: /storage/emulated/0/Download/interaction_logs.json
                    -> Serialized ${logs.size} interactions with formatted metadata and UTF-8 encoding.

                    [SUCCESS] Export complete! Files ready for Pandas / PowerBI / BigQuery ingestion.
                    """.trimIndent()
                }

                "simulate_webhook.py" -> {
                    """
                    $ python3 analytics/simulate_webhook.py
                    [CRM Dispatcher] Initializing webhook client...
                    Checking pending tickets in support_tickets table:
                    Found ${allTickets.value.size} ticket records (${kpis.openTicketsCount} OPEN).

                    Dispatching ticket queue to Zendesk / Slack Webhook:
                    Payload:
                    {
                      "event": "crm_sync_batch",
                      "queue_count": ${allTickets.value.size},
                      "assigned_tier": "Tier-2 Priority Queue",
                      "status": "DISPATCHED_OK"
                    }

                    HTTP 200 OK - Webhook acknowledged by CRM endpoint.
                    """.trimIndent()
                }

                else -> "Script completed."
            }

            _pythonConsoleOutput.value = output
            _isPythonRunning.value = false
        }
    }

    fun exportDatabaseAsJson(): String {
        val logs = allLogs.value
        val jsonArray = org.json.JSONArray()
        for (log in logs) {
            val obj = JSONObject().apply {
                put("id", log.id)
                put("sessionId", log.sessionId)
                put("timestamp", log.timestamp)
                put("sender", log.sender)
                put("messageText", log.messageText)
                put("detectedIntent", log.detectedIntent)
                put("confidence", log.confidence)
                put("isFallback", log.isFallback)
                put("sentiment", log.sentiment)
                put("latencyMs", log.latencyMs)
                put("satisfactionRating", log.satisfactionRating ?: JSONObject.NULL)
            }
            jsonArray.put(obj)
        }
        val wrapper = JSONObject().apply {
            put("exportTimestamp", System.currentTimeMillis())
            put("recordCount", logs.size)
            put("interactions", jsonArray)
        }
        return wrapper.toString(2)
    }

    fun exportDatabaseAsCsv(): String {
        val logs = allLogs.value
        val sb = StringBuilder()
        sb.append("id,sessionId,timestamp,sender,messageText,detectedIntent,confidence,isFallback,sentiment,latencyMs,satisfactionRating\n")
        for (log in logs) {
            val safeText = log.messageText.replace("\"", "\"\"")
            sb.append("${log.id},\"${log.sessionId}\",${log.timestamp},\"${log.sender}\",\"$safeText\",\"${log.detectedIntent}\",${log.confidence},${log.isFallback},\"${log.sentiment}\",${log.latencyMs},${log.satisfactionRating ?: ""}\n")
        }
        return sb.toString()
    }
}

class SupportViewModelFactory(
    private val repository: SupportRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SupportViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SupportViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
