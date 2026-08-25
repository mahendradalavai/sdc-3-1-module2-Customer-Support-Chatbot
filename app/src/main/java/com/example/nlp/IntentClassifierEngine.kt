package com.example.nlp

import com.example.data.model.DiagnosticStep
import com.example.data.model.IntentType
import com.example.data.model.QuickOption
import com.example.data.model.Sentiment
import com.example.data.model.StructuredPayload
import com.example.data.model.TicketPriority
import java.util.UUID
import java.util.regex.Pattern

data class ClassificationResult(
    val intent: IntentType,
    val confidence: Float,
    val isFallback: Boolean,
    val sentiment: Sentiment,
    val entities: Map<String, String>,
    val responseText: String,
    val structuredPayload: StructuredPayload?,
    val quickOptions: List<QuickOption>
)

object IntentClassifierEngine {

    // Keywords and weighted patterns for intents
    private val intentPatterns = mapOf(
        IntentType.ORDER_STATUS to listOf(
            "order", "package", "track", "tracking", "status", "shipment", "delivery", "where is", "dispatched",
            "shipped", "parcel", "courier", "fedex", "ups", "usps", "dhl", "transit", "arrive"
        ),
        IntentType.REFUND_RETURN to listOf(
            "refund", "return", "send back", "exchange", "money back", "replace", "damaged", "broken",
            "faulty", "defective", "wrong item", "return label", "compensation", "reimbursement"
        ),
        IntentType.BILLING_INVOICE to listOf(
            "bill", "billing", "invoice", "receipt", "charge", "overcharged", "card", "payment",
            "fee", "statement", "vat", "tax", "declined", "double charge", "charged twice", "credit card"
        ),
        IntentType.ACCOUNT_SECURITY to listOf(
            "password", "login", "reset", "2fa", "two-factor", "email", "security", "unauthorized",
            "locked out", "change password", "forgot password", "authenticator", "verification code"
        ),
        IntentType.TECH_SUPPORT to listOf(
            "crash", "bug", "error", "not working", "broken", "freeze", "blank screen", "bluetooth",
            "firmware", "glitch", "won't turn on", "slow", "fail", "connection failed", "update failed"
        ),
        IntentType.SUBSCRIPTION_MANAGE to listOf(
            "subscription", "cancel subscription", "upgrade plan", "downgrade", "membership",
            "pro tier", "renew", "billing cycle", "cancel membership", "trial"
        ),
        IntentType.SHIPPING_INFO to listOf(
            "shipping cost", "international shipping", "customs", "delivery days", "estimated shipping",
            "free shipping", "overnight shipping", "express delivery", "shipping policy"
        ),
        IntentType.STORE_CONTACT to listOf(
            "phone", "hours", "contact", "support phone", "email address", "office", "store location",
            "working hours", "open today", "call support", "headquarters"
        ),
        IntentType.WARRANTY_CLAIM to listOf(
            "warranty", "guarantee", "coverage", "warranty claim", "manufacture warranty",
            "repair policy", "1 year warranty", "extended warranty"
        ),
        IntentType.PRODUCT_INQUIRY to listOf(
            "specification", "specs", "features", "compatibility", "colors", "dimensions", "weight",
            "battery life", "price", "discount", "in stock"
        ),
        IntentType.HUMAN_ESCALATION to listOf(
            "human", "agent", "person", "representative", "manager", "operator", "speak to someone",
            "talk to human", "real person", "escalate", "agent please", "customer service rep"
        ),
        IntentType.FEEDBACK_COMPLAINT to listOf(
            "terrible", "awful", "great service", "complaint", "feedback", "manager complaint",
            "horrible experience", "love the app", "excellent support", "unacceptable"
        ),
        IntentType.GREETING to listOf(
            "hello", "hi", "hey", "good morning", "good evening", "good afternoon", "howdy", "sup", "greetings"
        )
    )

    private val positiveWords = setOf(
        "good", "great", "excellent", "awesome", "perfect", "thank", "thanks", "helpful", "wonderful", "love", "fast"
    )
    private val negativeWords = setOf(
        "terrible", "bad", "awful", "horrible", "hate", "worst", "angry", "frustrated", "broken", "useless", "scam", "ridiculous", "overcharged"
    )

    fun classify(query: String): ClassificationResult {
        val clean = query.trim().lowercase()
        val entities = extractEntities(query)
        val sentiment = detectSentiment(clean)

        // Evaluate intent scores
        var bestIntent = IntentType.FALLBACK
        var bestScore = 0.0f

        for ((intent, keywords) in intentPatterns) {
            var score = 0.0f
            var matches = 0
            for (kw in keywords) {
                if (clean.contains(kw)) {
                    matches++
                    // Exact match bonus
                    if (clean == kw || clean.startsWith("$kw ") || clean.endsWith(" $kw")) {
                        score += 0.45f
                    } else {
                        score += 0.25f
                    }
                }
            }

            // Regex entity bonuses
            if (intent == IntentType.ORDER_STATUS && entities.containsKey("order_id")) {
                score += 0.50f
            }
            if (intent == IntentType.BILLING_INVOICE && entities.containsKey("amount")) {
                score += 0.40f
            }
            if (intent == IntentType.ACCOUNT_SECURITY && entities.containsKey("email")) {
                score += 0.35f
            }

            if (matches > 1) {
                score += (matches - 1) * 0.15f
            }

            score = score.coerceAtMost(0.99f)

            if (score > bestScore) {
                bestScore = score
                bestIntent = intent
            }
        }

        // Check fallback threshold (confidence < 0.58)
        val isFallback = bestScore < 0.58f || bestIntent == IntentType.FALLBACK

        if (isFallback) {
            val fallbackResponse = buildFallbackResponse(query)
            return ClassificationResult(
                intent = IntentType.FALLBACK,
                confidence = if (bestScore > 0f) (bestScore * 0.7f).coerceAtLeast(0.20f) else 0.18f,
                isFallback = true,
                sentiment = sentiment,
                entities = entities,
                responseText = fallbackResponse.first,
                structuredPayload = fallbackResponse.second,
                quickOptions = fallbackResponse.third
            )
        }

        val (responseText, payload, quickOptions) = generateStructuredResponse(bestIntent, entities, query)

        return ClassificationResult(
            intent = bestIntent,
            confidence = bestScore.coerceIn(0.65f, 0.99f),
            isFallback = false,
            sentiment = sentiment,
            entities = entities,
            responseText = responseText,
            structuredPayload = payload,
            quickOptions = quickOptions
        )
    }

    private fun extractEntities(text: String): Map<String, String> {
        val map = mutableMapOf<String, String>()

        // Order ID pattern e.g. ORD-9842 or #ORD-12345
        val orderMatcher = Pattern.compile("(?i)#?(ORD-?\\d{3,8})").matcher(text)
        if (orderMatcher.find()) {
            map["order_id"] = orderMatcher.group(1)?.uppercase() ?: "ORD-9842"
        }

        // Email address
        val emailMatcher = Pattern.compile("[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\\.[a-zA-Z0-9-.]+").matcher(text)
        if (emailMatcher.find()) {
            map["email"] = emailMatcher.group()
        }

        // Currency Amount e.g. $49.99
        val amountMatcher = Pattern.compile("\\$\\d+(\\.\\d{2})?").matcher(text)
        if (amountMatcher.find()) {
            map["amount"] = amountMatcher.group()
        }

        return map
    }

    private fun detectSentiment(text: String): Sentiment {
        var pos = 0
        var neg = 0
        val tokens = text.split(Regex("\\s+"))
        for (t in tokens) {
            if (positiveWords.contains(t)) pos++
            if (negativeWords.contains(t)) neg++
        }
        return when {
            neg > pos -> Sentiment.NEGATIVE
            pos > neg -> Sentiment.POSITIVE
            else -> Sentiment.NEUTRAL
        }
    }

    private fun buildFallbackResponse(query: String): Triple<String, StructuredPayload, List<QuickOption>> {
        val message = "I couldn't quite pinpoint what you need for \"$query\". Here are some common support actions, or you can connect with a live representative right away:"
        val payload = StructuredPayload.ClarificationFallback(
            promptText = "Did you mean one of these topics?",
            suggestions = listOf(
                QuickOption("📦 Track Order", "Where is my order #ORD-9842?"),
                QuickOption("🔄 Return an Item", "I want to return a broken product"),
                QuickOption("💳 Billing & Invoice", "Can I download my recent invoice?"),
                QuickOption("🛠️ Technical Support", "My app is crashing repeatedly"),
                QuickOption("👤 Human Agent", "Connect me with a human representative")
            )
        )
        val quickOptions = listOf(
            QuickOption("Track Order", "Where is my order #ORD-9842?"),
            QuickOption("Return Item", "I want to return an item"),
            QuickOption("Talk to Human", "Connect me with a human agent"),
            QuickOption("View FAQs", "What are your support hours?")
        )
        return Triple(message, payload, quickOptions)
    }

    private fun generateStructuredResponse(
        intent: IntentType,
        entities: Map<String, String>,
        rawQuery: String
    ): Triple<String, StructuredPayload?, List<QuickOption>> {
        return when (intent) {
            IntentType.ORDER_STATUS -> {
                val orderId = entities["order_id"] ?: "ORD-9842"
                val text = "Here is the live status for order **$orderId**. It is currently in transit with express carrier FedEx."
                val payload = StructuredPayload.OrderTracker(
                    orderId = orderId,
                    carrier = "FedEx Express (Tracking #9824-7192-US)",
                    trackingNumber = "9824-7192-US",
                    estimatedDelivery = "Tomorrow by 4:30 PM",
                    currentStep = 3, // Out for delivery / in transit
                    itemsSummary = "1x Quantum Pro Wireless ANC Headset (Space Gray)",
                    deliveryAddress = "742 Evergreen Terrace, Springfield, OR"
                )
                val quicks = listOf(
                    QuickOption("📍 View Live Map", "Where is the courier right now?"),
                    QuickOption("📦 Change Address", "Can I change my delivery address?"),
                    QuickOption("🔄 Return Policy", "What is the return window?")
                )
                Triple(text, payload, quicks)
            }

            IntentType.REFUND_RETURN -> {
                val orderId = entities["order_id"] ?: "ORD-9842"
                val text = "We're sorry to hear there's an issue with your order! Your return request for **$orderId** has been verified and pre-approved."
                val payload = StructuredPayload.RefundCard(
                    orderId = orderId,
                    eligible = true,
                    returnWindowDaysLeft = 24,
                    refundAmount = "$129.99 (Original Payment Method)",
                    returnMethod = "Prepaid UPS Drop-off Label",
                    returnLabelReady = true
                )
                val quicks = listOf(
                    QuickOption("🏷️ Get Return Label", "Email me the prepaid return label"),
                    QuickOption("⚡ Instant Replacement", "Can I get an exchange instead of refund?"),
                    QuickOption("👤 Speak with Agent", "Connect me with a support specialist")
                )
                Triple(text, payload, quicks)
            }

            IntentType.BILLING_INVOICE -> {
                val amount = entities["amount"] ?: "$129.99"
                val text = "Here is your itemized billing statement and latest invoice breakdown for your recent purchase."
                val payload = StructuredPayload.BillingInvoice(
                    invoiceId = "INV-2026-0891",
                    date = "August 24, 2026",
                    subtotal = "$119.99",
                    tax = "$10.00",
                    totalAmount = amount,
                    paymentMethod = "Visa ending in •••• 4421",
                    status = "PAID (Processed)"
                )
                val quicks = listOf(
                    QuickOption("📄 Download PDF Receipt", "Download receipt as PDF"),
                    QuickOption("💳 Update Card", "How do I update my payment card?"),
                    QuickOption("❓ Dispute Charge", "I have an unrecognized charge")
                )
                Triple(text, payload, quicks)
            }

            IntentType.ACCOUNT_SECURITY -> {
                val email = entities["email"] ?: "user@domain.com"
                val text = "To safeguard your account, we have generated security instructions for **$email**. You can reset your credentials securely below."
                val payload = StructuredPayload.TroubleshootingGuide(
                    title = "Account Security & Password Reset",
                    deviceOrService = "Account Center",
                    steps = listOf(
                        DiagnosticStep(1, "Request Password Link", "We sent a single-use verification link to $email.", true),
                        DiagnosticStep(2, "Confirm Device Authorization", "Tap 'Allow' on your trusted mobile authenticator prompt.", false),
                        DiagnosticStep(3, "Set a Strong New Password", "Use at least 12 characters including symbols and uppercase.", false),
                        DiagnosticStep(4, "Enable Two-Factor Auth (2FA)", "Scan the QR code into Google Authenticator or 1Password.", false)
                    ),
                    estimatedMinutes = 3
                )
                val quicks = listOf(
                    QuickOption("🔒 Resend Reset Code", "Resend the password reset code"),
                    QuickOption("📱 Setup 2FA App", "How to configure 2FA authenticator?"),
                    QuickOption("👤 Contact Security Team", "My account was compromised")
                )
                Triple(text, payload, quicks)
            }

            IntentType.TECH_SUPPORT -> {
                val text = "Let's troubleshoot this technical glitch step-by-step. Follow these diagnostic steps to resolve 95% of connectivity and crashing issues:"
                val payload = StructuredPayload.TroubleshootingGuide(
                    title = "Hardware & Software Diagnostic Workflow",
                    deviceOrService = "Application / Device",
                    steps = listOf(
                        DiagnosticStep(1, "Power Cycle Device", "Hold the power button for 10 seconds to fully clear cache.", false),
                        DiagnosticStep(2, "Bluetooth Re-Pairing", "Forget the device in Bluetooth settings and re-scan.", false),
                        DiagnosticStep(3, "Check App Firmware Update", "Ensure you are running version v4.2.0 or later.", false),
                        DiagnosticStep(4, "Run Hardware Self-Test", "Press volume down + power for 3 seconds for diagnostic chime.", false)
                    ),
                    estimatedMinutes = 5
                )
                val quicks = listOf(
                    QuickOption("✅ Problem Solved!", "The diagnostic steps fixed my issue"),
                    QuickOption("❌ Still Crashing", "I completed all steps and it still fails"),
                    QuickOption("👤 Escalation Ticket", "Create an engineering support ticket")
                )
                Triple(text, payload, quicks)
            }

            IntentType.SUBSCRIPTION_MANAGE -> {
                val text = "Here are your active membership details. You have full control over your billing cycle and plan tier."
                val payload = StructuredPayload.SubscriptionDetails(
                    planName = "Pro Tier (Annual)",
                    pricePerMonth = "$14.99/mo (Billed annually at $179.88)",
                    renewalDate = "September 15, 2026",
                    features = listOf(
                        "Unlimited Priority Cloud Storage",
                        "24/7 VIP Live Agent Phone & Chat Access",
                        "AI Automated Summaries & Smart Tools",
                        "Early Access to Hardware Betas"
                    ),
                    status = "ACTIVE"
                )
                val quicks = listOf(
                    QuickOption("🔄 Upgrade to Enterprise", "What are enterprise features?"),
                    QuickOption("⏸️ Pause Subscription", "Can I pause my membership?"),
                    QuickOption("❌ Cancel Plan", "Cancel my subscription")
                )
                Triple(text, payload, quicks)
            }

            IntentType.HUMAN_ESCALATION -> {
                val ticketId = "TICK-" + (1000..9999).random()
                val text = "I am transferring your session to our live human support team. A dedicated agent will review your conversation history and take over immediately."
                val payload = StructuredPayload.HumanEscalation(
                    ticketId = ticketId,
                    queuePosition = 1,
                    estimatedWaitMinutes = 2,
                    assignedAgent = "Michael Vance (Senior Tier-2 Support)",
                    priority = TicketPriority.HIGH
                )
                val quicks = listOf(
                    QuickOption("📝 Add Issue Notes", "Add additional details to ticket"),
                    QuickOption("📞 Request Call Back", "Have an agent call my phone"),
                    QuickOption("❌ Cancel Escalation", "I found the answer myself")
                )
                Triple(text, payload, quicks)
            }

            IntentType.SHIPPING_INFO -> {
                val text = "📦 **Shipping Information & Rates:**\n\n• **Standard Ground**: 3–5 business days (Free for orders over $50)\n• **Express 2-Day**: 2 business days ($12.99)\n• **Next-Day Air**: 1 business day ($24.99)\n• **International**: 6–10 business days with full customs clearance support."
                val quicks = listOf(
                    QuickOption("Track Order", "Where is my order #ORD-9842?"),
                    QuickOption("International Rates", "What countries do you ship to?"),
                    QuickOption("Free Shipping", "How do I qualify for free shipping?")
                )
                Triple(text, null, quicks)
            }

            IntentType.STORE_CONTACT -> {
                val text = "📞 **Customer Support Contact Details:**\n\n• **Toll-Free Phone**: 1-800-555-0199 (Mon–Fri 8AM–8PM EST)\n• **Email**: support@example-brand.com\n• **Live Chat**: 24/7 in this app\n• **Headquarters**: 500 Tech Parkway, Suite 400, San Francisco, CA"
                val quicks = listOf(
                    QuickOption("👤 Talk to Agent", "Connect me to a live agent"),
                    QuickOption("📧 Email Support", "I want to send an email ticket"),
                    QuickOption("📦 Order Inquiry", "Where is my order?")
                )
                Triple(text, null, quicks)
            }

            IntentType.WARRANTY_CLAIM -> {
                val text = "🛡️ **1-Year Limited Manufacturer Warranty:**\n\nAll hardware units include full coverage for manufacturing defects, battery degradation below 80%, and hardware malfunctions. Replacements are shipped with free 2-day delivery."
                val quicks = listOf(
                    QuickOption("📋 File Warranty Claim", "I need to file a warranty claim for broken device"),
                    QuickOption("🔄 Return Item", "I want a refund instead"),
                    QuickOption("👤 Speak to Specialist", "Connect me to warranty team")
                )
                Triple(text, null, quicks)
            }

            IntentType.PRODUCT_INQUIRY -> {
                val text = "✨ **Quantum Pro Headset Specifications:**\n\n• **Active Noise Cancellation**: 42dB hybrid ANC\n• **Battery Life**: Up to 40 hours with Fast-Charge (10 min = 4 hours)\n• **Connectivity**: Bluetooth 5.4, Multipoint dual-device sync\n• **Price**: $129.99 (In stock in Matte Black & Space Gray)"
                val quicks = listOf(
                    QuickOption("🛒 Purchase Now", "How do I buy this?"),
                    QuickOption("📦 Shipping Options", "What is estimated delivery time?"),
                    QuickOption("🛡️ Warranty Info", "What warranty is included?")
                )
                Triple(text, null, quicks)
            }

            IntentType.FEEDBACK_COMPLAINT -> {
                val text = "Thank you for sharing your feedback with us. Your satisfaction is our top priority, and we log all feedback directly into our quality review pipeline. How can we make this right for you today?"
                val quicks = listOf(
                    QuickOption("👤 Speak to Supervisor", "I want to escalate to a manager"),
                    QuickOption("🔄 Request Refund", "I want a full refund"),
                    QuickOption("⭐ Rate Service", "I want to submit positive feedback")
                )
                Triple(text, null, quicks)
            }

            IntentType.GREETING -> {
                val text = "Hello! 👋 I'm your AI Customer Support Assistant. How can I help you today? You can ask about order tracking, returns, billing invoices, technical help, or ask to speak with a human agent."
                val quicks = listOf(
                    QuickOption("📦 Track Order", "Where is my order #ORD-9842?"),
                    QuickOption("🔄 Return Product", "I want to return a broken product"),
                    QuickOption("💳 Billing Question", "Can I download my recent invoice?"),
                    QuickOption("🛠️ Technical Support", "My app is crashing repeatedly")
                )
                Triple(text, null, quicks)
            }

            IntentType.FALLBACK -> buildFallbackResponse(rawQuery)
        }
    }
}
