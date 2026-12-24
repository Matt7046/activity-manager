import React from "react";
import "./PrivacyPolicyContent.css";

export default function PagePrivacyPolicyContent() {
  return (
    <main className="privacy-shell">
      <article className="privacy-paper privacy-container rounded-lg p-6">
        <h1 className="privacy-title">Privacy di Activity Manager</h1>
        <p className="privacy-text">Questa demo è destinata a prove con dati fittizi. Per gli inviti usa
          caselle di test sotto il tuo controllo. Evita nomi, foto e dati di minori reali.</p>
        <h2 className="privacy-subtitle">Profili e famiglia</h2>
        <p className="privacy-text">Usiamo email, credenziali e dati del profilo per gestire l’accesso.
          I collegamenti familiari permettono di condividere attività, immagini e punti con gli utenti
          collegati. Controlla chi ti ha invitato prima di confermare. Se un invito è inatteso, ignoralo.
          Per rimuovere un collegamento o chiedere aiuto scrivi a Matteo Santangelo.</p>
        <h2 className="privacy-subtitle">I tuoi diritti</h2>
        <p className="privacy-text">Puoi chiedere accesso, correzione o cancellazione scrivendo a{' '}
          <a className="underline" href="mailto:matteo.santangelo@colorsdev.tech">matteo.santangelo@colorsdev.tech</a>.
          Il testo completo descrive finalità, fornitori, tempi di conservazione e altri diritti.</p>
        <p><a className="underline" href="https://colorsdev.tech/privacy/">Informativa completa</a> ·{' '}
          <a className="underline" href="https://colorsdev.tech/termini/">Termini d’uso</a></p>
      </article>
    </main>
  );
}
