# Smart Business Finance Manager (SBFM)

SBFM is a beginner-friendly AI-powered business money management app.
You type simple lines like:
- `Paid rent 15000`
- `Sold goods 50000`
- `Received 8000 from Amit`

The system automatically classifies entries, updates cash/bank, tracks pending collections/payments, and generates reports.

## Project Structure

```text
SBFM/
|
|-- frontend/
|   |-- index.html
|   |-- style.css
|   |-- app.js
|   |-- react-components/
|
|-- backend/
|   |-- src/
|   |   |-- controllers/
|   |   |-- services/
|   |   |-- models/
|   |-- MainApplication.java
|   |-- pom.xml
|
|-- ai/
|   |-- ai_classifier.py
|   |-- ocr_reader.py
|
|-- database/
|   |-- schema.sql
|
|-- README.md
```

## 1) Prerequisites

- Java 17+
- Maven 3.9+
- Python 3.10+
- XAMPP (MySQL running)
- Optional for OCR: `pip install pytesseract pillow`
- Optional for OpenAI: `pip install openai`

## 2) Database Setup (XAMPP)

1. Start Apache and MySQL in XAMPP.
2. Open phpMyAdmin or MySQL CLI.
3. Run `database/schema.sql`.

## 3) Backend Setup

1. Go to backend folder:
   ```bash
   cd backend
   ```
2. Run app:
   ```bash
   mvn spring-boot:run
   ```

Backend runs on `http://localhost:8080`.

## 4) Frontend Setup

1. Open `frontend/index.html` in browser.
2. For easiest local serving, use any simple server (optional):
   ```bash
   cd frontend
   python -m http.server 5500
   ```
3. Open `http://localhost:5500`.

## 5) AI Classifier Setup

- Default mode: built-in rule logic works without API key.
- OpenAI mode: set env var before backend start.

Windows PowerShell:
```powershell
$env:OPENAI_API_KEY="your_key_here"
```

## 6) Important API Endpoints

- `POST /api/transactions/natural`
- `GET /api/dashboard`
- `GET /api/people/receivables`
- `GET /api/people/payables`
- `POST /api/scan` (bill/receipt upload)
- `GET /api/reports/{type}/download`
- `POST /api/assistant/ask`
- `GET /api/notifications/run`

## 7) Beginner Notes

- Users never need accounting terms in UI.
- Business entries are written in plain language.
- Internal backend logic handles classification and updates.
- Notification endpoint prints mock WhatsApp reminders to console.

## 8) Example Requests

### Add simple transaction
```json
POST /api/transactions/natural
{
  "text": "Paid electricity bill 3200 from bank"
}
```

### Ask assistant
```json
POST /api/assistant/ask
{
  "question": "Who has not paid me yet?"
}
```
