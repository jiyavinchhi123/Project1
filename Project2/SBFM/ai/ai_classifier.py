import json
import os
import re
import sys
from datetime import datetime


def extract_amount(text: str) -> float:
    match = re.search(r"(\d+[\d,]*\.?\d*)", text)
    if not match:
        return 0.0
    return float(match.group(1).replace(",", ""))


def pick_name(text: str) -> str:
    patterns = [r"from\s+([A-Za-z]+)", r"to\s+([A-Za-z]+)", r"by\s+([A-Za-z]+)"]
    for p in patterns:
        m = re.search(p, text, re.IGNORECASE)
        if m:
            name = m.group(1)
            if name.lower() not in ["cash", "bank"]:
                return name.title()
    return ""


def rule_based_classify(text: str) -> dict:
    t = text.lower().strip()
    amount = extract_amount(t)

    transaction_type = "expense"
    instrument = "bank" if "bank" in t else "cash"
    counterparty_type = "none"
    counterparty = pick_name(text)

    if any(k in t for k in ["sold", "sale", "earned", "income"]):
        transaction_type = "income"
        counterparty_type = "customer" if counterparty else "none"

    if any(k in t for k in ["customer", "owes me", "to receive"]):
        transaction_type = "income"
        counterparty_type = "customer"

    if any(k in t for k in ["received", "got payment", "collected"]):
        transaction_type = "received"
        counterparty_type = "customer" if counterparty else "none"

    if any(k in t for k in ["paid", "bill", "expense", "bought", "purchase"]):
        transaction_type = "expense"

    if any(k in t for k in ["supplier", "vendor"]):
        counterparty_type = "supplier"

    if "to " in t and transaction_type == "expense" and counterparty:
        counterparty_type = "supplier"

    return {
        "description": text,
        "amount": amount,
        "type": transaction_type,
        "instrument": instrument,
        "counterpartyType": counterparty_type,
        "counterparty": counterparty,
        "timestamp": datetime.utcnow().isoformat()
    }


def try_openai_classify(text: str):
    api_key = os.getenv("OPENAI_API_KEY", "").strip()
    if not api_key:
        return None

    try:
        from openai import OpenAI
        client = OpenAI(api_key=api_key)

        prompt = (
            "Classify this business money event into JSON with keys: "
            "description, amount, type(income|expense|received|paid), "
            "instrument(cash|bank), counterpartyType(customer|supplier|none), counterparty. "
            f"Event: {text}"
        )

        response = client.responses.create(model="gpt-4o-mini", input=prompt, temperature=0)
        raw = response.output_text.strip()
        return json.loads(raw)
    except Exception:
        return None


def ask_with_context(question: str, context_json: str) -> dict:
    api_key = os.getenv("OPENAI_API_KEY", "").strip()
    if api_key:
        try:
            from openai import OpenAI
            client = OpenAI(api_key=api_key)
            prompt = (
                "You are a beginner-friendly business finance assistant. "
                "Use this JSON context to answer clearly in one short paragraph. "
                f"Context: {context_json}\nQuestion: {question}"
            )
            response = client.responses.create(model="gpt-4o-mini", input=prompt, temperature=0.2)
            return {"answer": response.output_text.strip()}
        except Exception:
            pass

    try:
        context = json.loads(context_json)
    except Exception:
        context = {}

    q = question.lower()
    if "how much" in q and "earn" in q:
        return {"answer": f"Your current month profit is {context.get('monthProfit', 0)}."}
    if "who" in q and "not paid" in q:
        names = [row.get("name", "Unknown") for row in context.get("receivables", [])]
        if not names:
            return {"answer": "Great news. Nobody is pending right now."}
        return {"answer": "Pending customers: " + ", ".join(names)}
    if "why" in q and "profit" in q:
        return {"answer": "Profit usually drops when expenses rise or collections are delayed. Check pending customer payments first."}

    return {"answer": "I can help with earnings, pending collections, payables, and profit trends."}


def main():
    if len(sys.argv) < 2:
        print(json.dumps({"error": "Usage: classify <text> OR ask <question> <context_json>"}))
        return

    mode = sys.argv[1]

    if mode == "classify":
        text = sys.argv[2] if len(sys.argv) > 2 else ""
        result = try_openai_classify(text)
        if not result:
            result = rule_based_classify(text)
        print(json.dumps(result, ensure_ascii=True))
        return

    if mode == "ask":
        question = sys.argv[2] if len(sys.argv) > 2 else ""
        context_json = sys.argv[3] if len(sys.argv) > 3 else "{}"
        result = ask_with_context(question, context_json)
        print(json.dumps(result, ensure_ascii=True))
        return

    print(json.dumps({"error": "Unknown mode"}))


if __name__ == "__main__":
    main()
