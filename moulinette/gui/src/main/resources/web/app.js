/* Terminal web de la Piscine Java : chaque ligne validée part en POST /api/terminal,
 * la réponse (CommandResult) s'affiche. Le prompt est rendu côté client. */
(function () {
  "use strict";

  const BACKSPACE = String.fromCharCode(127); // DEL, envoyé par xterm.js
  const term = new Terminal({
    cols: 86, rows: 22,
    cursorBlink: true,
    fontSize: 15,
    fontFamily: "Consolas, 'Courier New', monospace",
    theme: { background: "#142a40", foreground: "#e1edf9", cursor: "#61ddc1" },
  });
  term.open(document.getElementById("terminal"));

  let branch = "?";
  let ready = false;
  let buffer = "";
  let busy = false;
  let closed = false;
  let notices = [];

  function writeLines(text) {
    term.write(text.replace(/\r?\n/g, "\r\n"));
  }

  function prompt() {
    term.write("piscine[" + branch + "]> ");
  }

  async function refreshState() {
    try {
      const r = await fetch("/api/state", { headers: Cle.headers() });
      const s = await r.json();
      branch = s.branch;
      if (Array.isArray(s.notices)) notices = s.notices;
      document.getElementById("workspace").textContent = "Dossier de travail · " + s.repoRoot;
    } catch (e) {
      /* serveur arrêté : on garde l'état courant */
    }
  }

  async function run(line) {
    busy = true;
    try {
      const r = await fetch("/api/terminal", {
        method: "POST",
        headers: Cle.headers({ "Content-Type": "application/json" }),
        body: JSON.stringify({ cmd: line }),
      });
      if (!r.ok) {
        const text = await r.text();
        writeLines("\n" + (Cle.refused(r.status, text) ? text : "Erreur de communication avec l'application locale.") + "\n");
        return;
      }
      const res = await r.json();
      if (res.output && res.output.length > 0) {
        writeLines(res.output);
        if (!res.output.endsWith("\n")) term.write("\r\n");
      }
      if (res.shouldExit) {
        closed = true;
        writeLines("Session terminée. Vous pouvez fermer cet onglet.\n");
        return;
      }
      await refreshState();
      window.dispatchEvent(new Event("piscine:refresh"));
    } catch (e) {
      writeLines("\nErreur de communication avec l'application locale.\n");
    } finally {
      busy = false;
      if (!closed) prompt();
    }
  }

  term.onData(function (data) {
    if (busy || closed) return;
    for (const ch of data) {
      if (ch === "\r") {
        term.write("\r\n");
        const line = buffer.trim();
        buffer = "";
        if (line.length === 0) { prompt(); continue; }
        run(line);
        break;
      } else if (ch === BACKSPACE || ch === "\b") {
        if (buffer.length > 0) {
          buffer = buffer.slice(0, -1);
          term.write("\b \b");
        }
      } else if (ch >= " ") {
        buffer += ch;
        term.write(ch);
      }
    }
  });

  window.piscineTerm = term;
  window.addEventListener("piscine:branch", event => {
    if (ready && branch !== event.detail && !busy && !closed) {
      branch = event.detail;
      term.write("\r\n");
      prompt();
      term.write(buffer);
    }
  });

  (async function init() {
    await refreshState();
    ready = true;
    writeLines("Piscine Java — console locale. Tapez `help` pour la liste des commandes.\n");
    notices.forEach((notice) => writeLines(notice + "\n"));
    prompt();

  })();
})();
