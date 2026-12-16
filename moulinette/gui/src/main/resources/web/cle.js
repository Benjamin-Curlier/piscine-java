/* Clé de session de l’interface locale. L’adresse ouverte au lancement porte ?cle=… :
 * la clé est rangée pour cette origine, port compris, puis retirée de la barre d’adresse.
 * Chaque appel à /api/ la renvoie dans l’en-tête X-Piscine-Cle. Si le navigateur refuse le
 * stockage, les pages de l’interface ouvertes dans un autre onglet la reçoivent par leur adresse. */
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
  const stored = () => {
    try { return localStorage.getItem(name); } catch { return null; }
  };
  // Relue à chaque appel : un nouvel onglet ouvert au lancement suivant sur le même port la remplace.
  const current = () => stored() || fromUrl;

  function show(message) {
    let banner = document.getElementById("cle-refusee");
    if (!banner) {
      banner = document.createElement("div");
      banner.id = "cle-refusee";
      banner.setAttribute("role", "alert");
      // En haut de la colonne des pages : le menu et le logo restent visibles, la page descend d’autant.
      (document.getElementById("frame") || document.body).prepend(banner);
      // Sans clé, la page reste vide : le texte d’attente « Ouverture… » ne s’affiche plus.
      document.body.classList?.add("cle-refusee");
    }
    banner.textContent = message;
  }

  return {
    headers(extra = {}) {
      const value = current();
      return value ? {...extra, "X-Piscine-Cle": value} : extra;
    },
    /** « &cle=… » à ajouter à l’adresse d’une page de l’interface qui appelle /api/, comme le plateau
     *  /cap/. Vide quand la clé est rangée : la page la relit elle-même, sans l’exposer dans l’adresse. */
    query() {
      return !stored() && fromUrl ? "&cle=" + encodeURIComponent(fromUrl) : "";
    },
    /** Vrai si le serveur a refusé la clé. Le message reste alors affiché en haut de la page. */
    refused(status, text) {
      if (status !== 403 || !String(text).startsWith("Clé de session")) return false;
      show(text);
      return true;
    }
  };
})();
