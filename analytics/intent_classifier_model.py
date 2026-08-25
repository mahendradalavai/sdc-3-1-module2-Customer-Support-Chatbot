"""
Customer Support NLP Intent Classifier Model
Implements rule-based keyword matching, regex entity extractors,
n-gram scoring, and fallback heuristics for support intents.
"""

import re
from typing import Dict, List, Tuple, Optional

INTENT_RULES = {
    "ORDER_STATUS": {
        "keywords": ["order", "package", "track", "tracking", "status", "shipment", "delivery", "where is", "dispatch"],
        "regex": r"(#?ORD-?\d+|tracking\s+(?:number|id)?\s*:?\s*\w+)",
        "priority": 1
    },
    "REFUND_RETURN": {
        "keywords": ["refund", "return", "send back", "exchange", "money back", "replace", "damaged", "wrong item", "faulty"],
        "regex": r"(refund|return|exchange)",
        "priority": 1
    },
    "BILLING_INVOICE": {
        "keywords": ["bill", "billing", "invoice", "receipt", "charge", "overcharged", "card", "payment", "fee", "statement"],
        "regex": r"(\$\d+|\binvoice\b|\breceipt\b)",
        "priority": 1
    },
    "ACCOUNT_SECURITY": {
        "keywords": ["password", "login", "reset", "2fa", "two-factor", "email", "security", "unauthorized", "locked out"],
        "regex": r"(password|2fa|login|account)",
        "priority": 1
    },
    "TECH_SUPPORT": {
        "keywords": ["crash", "bug", "error", "not working", "broken", "freeze", "blank screen", "bluetooth", "firmware", "glitch"],
        "regex": r"(crash|error\s*\d*|bug|glitch)",
        "priority": 1
    },
    "SUBSCRIPTION_MANAGE": {
        "keywords": ["subscription", "cancel", "upgrade", "downgrade", "membership", "plan", "renew", "pro tier"],
        "regex": r"(cancel|upgrade|subscription|plan)",
        "priority": 1
    },
    "SHIPPING_INFO": {
        "keywords": ["shipping cost", "international shipping", "customs", "delivery days", "courier", "express delivery"],
        "regex": r"(shipping|delivery\s+time|international)",
        "priority": 2
    },
    "STORE_CONTACT": {
        "keywords": ["phone", "hours", "contact", "email", "address", "location", "headquarters", "office", "working hours"],
        "regex": r"(phone|hours|contact|call)",
        "priority": 2
    },
    "WARRANTY_CLAIM": {
        "keywords": ["warranty", "guarantee", "coverage", "repair", "claim", "replacement policy"],
        "regex": r"(warranty|guarantee)",
        "priority": 2
    },
    "HUMAN_ESCALATION": {
        "keywords": ["human", "agent", "person", "representative", "manager", "operator", "speak to someone", "real person"],
        "regex": r"(human|agent|person|representative)",
        "priority": 1
    },
    "GREETING": {
        "keywords": ["hello", "hi", "hey", "good morning", "good evening", "howdy", "greetings"],
        "regex": r"^(hi|hello|hey|greetings)",
        "priority": 3
    }
}

class SupportIntentClassifier:
    def __init__(self, confidence_threshold: float = 0.55):
        self.confidence_threshold = confidence_threshold

    def extract_entities(self, text: str) -> Dict[str, str]:
        entities = {}
        # Order ID pattern
        order_match = re.search(r"ORD-?\d+", text, re.IGNORECASE)
        if order_match:
            entities["order_id"] = order_match.group(0).upper()

        # Email pattern
        email_match = re.search(r"[a-zA-Z0-9_.+-]+@[a-zA-Z0-9-]+\.[a-zA-Z0-9-.]+", text)
        if email_match:
            entities["email"] = email_match.group(0)

        # Dollar amount pattern
        amount_match = re.search(r"\$\d+(\.\d{2})?", text)
        if amount_match:
            entities["amount"] = amount_match.group(0)

        return entities

    def classify(self, text: str) -> Tuple[str, float, bool, Dict[str, str]]:
        clean_text = text.lower().strip()
        entities = self.extract_entities(text)

        best_intent = "FALLBACK"
        best_score = 0.0

        for intent, config in INTENT_RULES.items():
            matched_keywords = sum(1 for kw in config["keywords"] if kw in clean_text)
            regex_matched = 1 if re.search(config["regex"], clean_text, re.IGNORECASE) else 0

            # Calculate score
            score = 0.0
            if matched_keywords > 0:
                score += min(0.7, 0.4 + (matched_keywords * 0.15))
            if regex_matched:
                score += 0.35

            score = min(0.99, score)

            if score > best_score:
                best_score = score
                best_intent = intent

        is_fallback = best_score < self.confidence_threshold
        if is_fallback:
            best_intent = "FALLBACK"
            best_score = max(0.15, best_score)

        return best_intent, round(best_score, 2), is_fallback, entities

if __name__ == "__main__":
    clf = SupportIntentClassifier()
    test_queries = [
        "Where is my package #ORD-98421?",
        "I need a refund for this broken device",
        "Why was I charged $49.99 on my invoice?",
        "Please connect me to a human representative",
        "Reset my 2FA authentication password for user@example.com",
        "xyz random noise nothing meaningful here"
    ]
    print("Testing SupportIntentClassifier:")
    for query in test_queries:
        intent, conf, fallback, ents = clf.classify(query)
        print(f"Query: '{query}' -> Intent: {intent} (Conf: {conf}, Fallback: {fallback}, Entities: {ents})")
