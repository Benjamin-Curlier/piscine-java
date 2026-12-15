#!/usr/bin/env bash
# Conserve le point d'entrée historique. MVN=./mvnw fonctionne depuis la racine.
set -eu
exec python3 "$(dirname "$0")/valider-solutions.py"
