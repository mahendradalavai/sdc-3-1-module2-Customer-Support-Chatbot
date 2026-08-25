package com.example.data.model

enum class IntentType(val displayName: String, val category: String) {
    ORDER_STATUS("Order Status & Tracking", "E-Commerce"),
    REFUND_RETURN("Refund & Returns", "E-Commerce"),
    BILLING_INVOICE("Billing & Invoices", "Finance"),
    ACCOUNT_SECURITY("Account & Password", "Security"),
    TECH_SUPPORT("Technical Support", "Support"),
    SUBSCRIPTION_MANAGE("Subscription Management", "Account"),
    SHIPPING_INFO("Shipping & Delivery Info", "Logistics"),
    STORE_CONTACT("Hours & Contact Info", "General"),
    WARRANTY_CLAIM("Warranty & Guarantee", "Policies"),
    PRODUCT_INQUIRY("Product Details", "Sales"),
    HUMAN_ESCALATION("Human Agent Request", "Escalation"),
    FEEDBACK_COMPLAINT("Feedback & Review", "Feedback"),
    GREETING("Greeting & Help", "Conversational"),
    FALLBACK("Unrecognized / Fallback", "System")
}

enum class MessageSender {
    USER, BOT, HUMAN_AGENT, SYSTEM
}

enum class Sentiment {
    POSITIVE, NEUTRAL, NEGATIVE
}

enum class TicketPriority {
    LOW, MEDIUM, HIGH, CRITICAL
}

enum class TicketStatus {
    OPEN, IN_PROGRESS, RESOLVED
}

sealed class StructuredPayload {
    data class OrderTracker(
        val orderId: String,
        val carrier: String,
        val trackingNumber: String,
        val estimatedDelivery: String,
        val currentStep: Int, // 0 to 4 (Ordered, Packed, Shipped, Out for Delivery, Delivered)
        val itemsSummary: String,
        val deliveryAddress: String
    ) : StructuredPayload()

    data class RefundCard(
        val orderId: String,
        val eligible: Boolean,
        val returnWindowDaysLeft: Int,
        val refundAmount: String,
        val returnMethod: String,
        val returnLabelReady: Boolean
    ) : StructuredPayload()

    data class BillingInvoice(
        val invoiceId: String,
        val date: String,
        val subtotal: String,
        val tax: String,
        val totalAmount: String,
        val paymentMethod: String,
        val status: String
    ) : StructuredPayload()

    data class TroubleshootingGuide(
        val title: String,
        val deviceOrService: String,
        val steps: List<DiagnosticStep>,
        val estimatedMinutes: Int
    ) : StructuredPayload()

    data class SubscriptionDetails(
        val planName: String,
        val pricePerMonth: String,
        val renewalDate: String,
        val features: List<String>,
        val status: String
    ) : StructuredPayload()

    data class HumanEscalation(
        val ticketId: String,
        val queuePosition: Int,
        val estimatedWaitMinutes: Int,
        val assignedAgent: String,
        val priority: TicketPriority
    ) : StructuredPayload()

    data class ClarificationFallback(
        val promptText: String,
        val suggestions: List<QuickOption>
    ) : StructuredPayload()
}

data class DiagnosticStep(
    val stepNumber: Int,
    val title: String,
    val instruction: String,
    var isCompleted: Boolean = false
)

data class QuickOption(
    val title: String,
    val queryText: String,
    val iconName: String = "help"
)

data class ChatMessage(
    val id: String,
    val text: String,
    val sender: MessageSender,
    val timestamp: Long = System.currentTimeMillis(),
    val intent: IntentType = IntentType.GREETING,
    val confidence: Float = 1.0f,
    val isFallback: Boolean = false,
    val sentiment: Sentiment = Sentiment.NEUTRAL,
    val structuredPayload: StructuredPayload? = null,
    val quickOptions: List<QuickOption> = emptyList(),
    val rating: Int? = null,
    val feedbackSubmitted: Boolean = false,
    val latencyMs: Long = 0
)

data class AnalyticsKpis(
    val totalInteractions: Int,
    val fallbackCount: Int,
    val fallbackRatePct: Float,
    val averageConfidence: Float,
    val averageLatencyMs: Long,
    val csatScorePct: Float,
    val positiveRatingsCount: Int,
    val totalRatingsCount: Int,
    val intentDistribution: Map<String, Int>,
    val sentimentDistribution: Map<Sentiment, Int>,
    val openTicketsCount: Int
)
