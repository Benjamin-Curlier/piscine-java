/* Clé de session de l’interface locale. L’adresse ouverte au lancement porte ?cle=… :
 * la clé est rangée pour cette origine, port compris, puis retirée de la barre d’adresse.
 * Chaque appel à /api/ la renvoie dans l’en-tête X-Piscine-Cle. */
"use strict";

const Cle = (() => {
  const name = "piscine-cle";
  const params = new URLSearchParams(location.search);
  const fromUrl = params.get("cle");
  if (fromUrl) {
    try {
      localStorage.setItem(name, fromUrl);
      params.delete("cle");
      const rest = params.toString();
      history.replaceState(history.state, "", location.pathname + (rest ? "?" + rest : "") + location.hash);
    } catch { /* Stockage refusé : la clé reste dans l’adresse pour un rechargement. */ }
  }
  // Relue à chaque appel : un nouvel onglet ouvert au lancement suivant sur le même port la remplace.
  const current = () => {
    try { return localStorage.getItem(name) || fromUrl; } catch { return fromUrl; }
  };

  function show(message) {
    let banner = document.getElementById("cle-refusee");
    if (!banner) {
      banner = document.createElement("div");
      banner.id = "cle-refusee";
      banner.setAttribute("role", "alert");
      document.body.prepend(banner);
    }
    banner.textContent = message;
  }

  return {
    headers(extra = {}) {
      const value = current();
      return value ? {...extra, "X-Piscine-Cle": value} : extra;
    },
    /** Vrai si le serveur a refusé la clé. Le message reste alors affiché en haut de la page. */
    refused(status, text) {
      if (status !== 403 || !String(text).startsWith("Clé de session")) return false;
      show(text);
      return true;
    }
  };
})();
