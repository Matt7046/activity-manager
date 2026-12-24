"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";

export default function Recover() {
  const code = useRef("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState(false);

  useEffect(() => {
    const fragment = window.location.hash.slice(1);
    if (fragment) {
      window.history.replaceState(window.history.state, "", window.location.pathname);
      if (/^[A-Za-z0-9_-]{43}$/.test(fragment)) code.current = fragment;
    }
    if (!code.current) setMessage("Apri il link ricevuto per email, oppure richiedine uno nuovo.");
  }, []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy || !code.current) return;
    const form = event.currentTarget;
    const fields = new FormData(form);
    const password = String(fields.get("password") ?? "");
    if (password !== fields.get("confirm") || password.trim().length < 12) {
      setMessage("Usa almeno 12 caratteri e ripeti la stessa password.");
      return;
    }
    setBusy(true);
    try {
      const response = await fetch("/api/userpoint/dati/user/reset/password", {
        method: "POST",
        credentials: "omit",
        cache: "no-store",
        referrerPolicy: "no-referrer",
        headers: { "Content-Type": "application/json", "X-Recovery-Code": code.current },
        body: JSON.stringify({ password })
      });
      if (response.ok && (await response.json()).status === 200) {
        code.current = "";
        form.reset();
        setDone(true);
        setMessage("Password aggiornata. Ora puoi accedere.");
      } else {
        setMessage("Il link è scaduto, è già stato usato o non è valido. Richiedine uno nuovo.");
      }
    } catch {
      setMessage("Connessione interrotta. Verifica l’accesso prima di riprovare.");
    } finally { setBusy(false); }
  }

  return (
    <main className="mx-auto max-w-md space-y-5 px-6 py-16">
      <h1 className="text-2xl font-bold">Imposta la password</h1>
      {!done && <form onSubmit={submit} className="space-y-4">
        <p>Il link vale 20 minuti e può essere usato una volta.</p>
        {["password", "confirm"].map(name =>
          <label key={name} className="block">
            {name === "password" ? "Nuova password, almeno 12 caratteri" : "Ripeti la password"}
            <input className="mt-1 block w-full rounded border p-3" type="password" name={name}
              required autoComplete="new-password" minLength={12} maxLength={4096}/>
          </label>
        )}
        <button className="rounded bg-blue-700 px-5 py-3 text-white" disabled={busy} type="submit">
          {busy ? "Salvataggio…" : "Salva password"}
        </button>
      </form>}
      <p role="status">{message}</p>
      <a className="underline" href="/">Torna all’accesso</a>
    </main>
  );
}
