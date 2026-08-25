"""
Support Ticket Webhook & Escalation Dispatcher
Demonstrates automated integration with CRM (Zendesk / Freshdesk / Slack)
for human agent escalations.
"""

import json
from typing import Dict, Any

def dispatch_ticket_to_crm(ticket: Dict[str, Any]) -> Dict[str, Any]:
    print(f"[CRM Dispatch] Forwarding Ticket #{ticket.get('ticketId')} to support queue...")
    payload = {
        "event": "ticket_created",
        "ticket_id": ticket.get("ticketId"),
        "customer": ticket.get("customerName", "Anonymous Customer"),
        "subject": ticket.get("subject", "General Support Inquiry"),
        "priority": ticket.get("priority", "MEDIUM"),
        "status": "QUEUED_FOR_AGENT",
        "timestamp": ticket.get("createdAt")
    }
    print(f"[CRM Dispatch] Payload delivered: {json.dumps(payload, indent=2)}")
    return {"status": "SUCCESS", "crm_ticket_id": f"CRM-{ticket.get('ticketId')}", "assigned_agent": "Support Specialist Tier 2"}

if __name__ == "__main__":
    sample_ticket = {
        "ticketId": "TICK-8491",
        "customerName": "Jane Doe",
        "subject": "Hardware failure on SmartSpeaker X2",
        "priority": "HIGH",
        "createdAt": 1787633517000
    }
    dispatch_ticket_to_crm(sample_ticket)
