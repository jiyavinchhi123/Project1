const API_BASE = "http://localhost:8080/api";

function money(value) {
  return new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 }).format(value || 0);
}

function App() {
  const [entryText, setEntryText] = React.useState("");
  const [assistantQuestion, setAssistantQuestion] = React.useState("");
  const [assistantAnswer, setAssistantAnswer] = React.useState("Ask anything about your business money movement.");
  const [dashboard, setDashboard] = React.useState({ cashBalance: 0, bankBalance: 0, monthProfit: 0, willReceive: 0, needToPay: 0 });
  const [receivables, setReceivables] = React.useState([]);
  const [payables, setPayables] = React.useState([]);
  const [status, setStatus] = React.useState("Ready");

  async function loadDashboard() {
    const [d, r, p] = await Promise.all([
      fetch(`${API_BASE}/dashboard`).then((res) => res.json()),
      fetch(`${API_BASE}/people/receivables`).then((res) => res.json()),
      fetch(`${API_BASE}/people/payables`).then((res) => res.json())
    ]);
    setDashboard(d);
    setReceivables(r);
    setPayables(p);
  }

  React.useEffect(() => {
    loadDashboard().catch(() => setStatus("Could not load data. Start backend and database first."));
  }, []);

  async function submitNaturalEntry() {
    if (!entryText.trim()) return;
    setStatus("Understanding your entry...");
    const res = await fetch(`${API_BASE}/transactions/natural`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ text: entryText })
    });
    const data = await res.json();
    setStatus(`Saved: ${data.description || "Transaction"}`);
    setEntryText("");
    await loadDashboard();
  }

  async function askAssistant() {
    if (!assistantQuestion.trim()) return;
    setAssistantAnswer("Thinking...");
    const res = await fetch(`${API_BASE}/assistant/ask`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ question: assistantQuestion })
    });
    const data = await res.json();
    setAssistantAnswer(data.answer || "No answer available.");
  }

  async function uploadBill(file) {
    if (!file) return;
    setStatus("Reading bill/receipt...");
    const formData = new FormData();
    formData.append("file", file);
    const res = await fetch(`${API_BASE}/scan`, { method: "POST", body: formData });
    const data = await res.json();
    if (data.suggestedText) {
      setEntryText(data.suggestedText);
      setStatus("Bill read. Review the line and click Save Entry.");
    } else {
      setStatus("Could not read the file.");
    }
  }

  function downloadReport(type) {
    window.open(`${API_BASE}/reports/${type}/download`, "_blank");
  }

  return (
    <div className="container">
      <h1>Smart Business Finance Manager</h1>
      <p>Tell the app what happened. It organizes everything automatically.</p>

      <div className="card">
        <h2>Quick Entry</h2>
        <textarea value={entryText} onChange={(e) => setEntryText(e.target.value)} placeholder='Example: "Paid electricity bill 3200 from bank"' />
        <div className="row" style={{ marginTop: 10 }}>
          <button onClick={submitNaturalEntry}>Save Entry</button>
          <span className="badge">{status}</span>
        </div>
      </div>

      <div className="card">
        <h2>Upload Bill / Receipt</h2>
        <input type="file" accept="image/*,.pdf" onChange={(e) => uploadBill(e.target.files[0])} />
      </div>

      <div className="card">
        <h2>Business Snapshot</h2>
        <div className="grid">
          <div className="stat"><div className="stat-title">Cash Balance</div><div className="stat-value">{money(dashboard.cashBalance)}</div></div>
          <div className="stat"><div className="stat-title">Bank Balance</div><div className="stat-value">{money(dashboard.bankBalance)}</div></div>
          <div className="stat"><div className="stat-title">This Month Profit</div><div className="stat-value">{money(dashboard.monthProfit)}</div></div>
          <div className="stat"><div className="stat-title">Money I Will Receive</div><div className="stat-value">{money(dashboard.willReceive)}</div></div>
          <div className="stat"><div className="stat-title">Money I Need To Pay</div><div className="stat-value">{money(dashboard.needToPay)}</div></div>
        </div>
      </div>

      <div className="card grid">
        <div>
          <h2>Money I Will Receive</h2>
          <ul className="list">{receivables.map((row) => <li key={row.id}>{row.name}: {money(row.amount)}</li>)}</ul>
        </div>
        <div>
          <h2>Money I Need To Pay</h2>
          <ul className="list">{payables.map((row) => <li key={row.id}>{row.name}: {money(row.amount)}</li>)}</ul>
        </div>
      </div>

      <div className="card">
        <h2>Reports</h2>
        <div className="grid">
          <button className="secondary" onClick={() => downloadReport("profit-loss")}>Download Profit & Loss PDF</button>
          <button className="secondary" onClick={() => downloadReport("balance-sheet")}>Download Balance Sheet PDF</button>
          <button className="secondary" onClick={() => downloadReport("cash-flow")}>Download Cash Flow PDF</button>
        </div>
      </div>

      <div className="card">
        <h2>AI Financial Assistant</h2>
        <input value={assistantQuestion} onChange={(e) => setAssistantQuestion(e.target.value)} placeholder='Example: "Who has not paid me yet?"' />
        <div className="row" style={{ marginTop: 10 }}><button className="warn" onClick={askAssistant}>Ask</button></div>
        <p>{assistantAnswer}</p>
      </div>
    </div>
  );
}

ReactDOM.createRoot(document.getElementById("root")).render(<App />);
