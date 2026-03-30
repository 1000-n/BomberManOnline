# SAÉ 4 — Bomberman réseau temps réel
## Contexte Claude Code

> **Université de Caen Normandie — BUT Informatique 2025-2026**
> Groupe : `fr.sae2026.s4.ajqmgabb`

---

## 1. Vue d'ensemble du projet

Développement d'un **Bomberman multijoueur en réseau, temps réel**, en Java/Kotlin + JavaFX.

- Le jeu se déroule dans un labyrinthe 2D parfait (tout endroit accessible depuis tout autre endroit).
- Les joueurs posent des bombes pour éliminer leurs adversaires. Objectif : être le dernier survivant.
- Deux modes : **hors ligne** (contre des IA) et **en ligne** (multijoueur réseau via TCP).
- Les métriques (rayon explosion, nb bombes, recharge) sont configurables.

---

## 2. Architecture — 3 modules Maven

```
SAE4/
├── common/          # Code partagé client + serveur
├── server/          # Logique de jeu, sessions, lobbies
└── client/          # UI JavaFX, graphismes, animations
```

### `common`
- Modèle de données (entités : `Player`, `Bomb`, `Explosion`, `Cell`, `Maze`)
- Protocole réseau : classes de messages typés (sérialisés en **binaire**, pas JSON/XML)
- DTOs : `InitDTO` (complet au démarrage) + DTOs légers pour les mises à jour temps réel
- `Logger` : **Singleton**, affichage console + écriture fichiers (pattern **Chaîne de responsabilité**)
- Génération de labyrinthe parfait via pattern **Fabrique** (2 algos minimum : exploration exhaustive + fusion aléatoire de chemin)

### `server`
- `ServerSocket` en boucle infinie dans le thread principal
- `ClientHandler extends Thread` — un par client connecté, thread-safe
- Collection de `ClientHandler` protégée : `Collections.synchronizedList` ou blocs `synchronized`
- Identification et routage des messages entrants : pattern **Commande** (éviter if/else sur les types)
- Gestion des salons (lobbies) : liste, rejoindre, chat, prêt, compte à rebours, lancement
- Initialisation de partie : diffusion des données + mécanisme ACK (timeout si client lent)
- Boucle de jeu : **60 itérations/seconde** dans un thread dédié par partie
- **3 stratégies d'IA minimum** (ex : agressive, survie, équilibrée)

### `client`
- Chaque vue = 1 fichier FXML + 1 contrôleur
- `NetworkManager` **Singleton** : unique récepteur des messages serveur → notifie les contrôleurs (pattern **Observateur**)
- Thread secondaire en écoute permanente du serveur
- Rendu via `Canvas` JavaFX — sprites animés (cycle d'images)
- Modèle client étendu : index de sprite courant, `update()` redéfinie pour avancer l'animation
- Mécanisme de **threshold** : si écart position réelle/calculée < seuil → glissement fluide, sinon téléportation
- Pattern **Décorateur** (ou héritage) pour séparer les données serveur des données visuelles côté client

---

## 3. Design Patterns requis

| Pattern | Où |
|---|---|
| **Singleton** | `Logger`, `NetworkManager` |
| **Fabrique** | Génération de labyrinthe |
| **Observateur** | `NetworkManager` → contrôleurs JavaFX |
| **Commande** | Routage des messages côté serveur |
| **Chaîne de responsabilité** | Logger (console → fichier) *(extension)* |
| **Décorateur** | Entités client vs serveur |

---

## 4. Protocole réseau

- Transport : **TCP** (fiabilité) pour tout sauf les positions en jeu
- Extension : **UDP** pour les coordonnées joueurs (fraîcheur > fiabilité)
  - Gérer les paquets UDP hors-ordre (ignorer si numéro de frame < frame courante)
  - Chaque paquet UDP contient un ID client unique (non diffusé aux autres joueurs)
- Format : **binaire** (pas de texte brut JSON/XML) — meilleure perf + résistance au reverse engineering
- Types de messages exemples : connexion, rejoindre salon, prêt, mouvement, pose bombe, chat, état jeu

---

## 5. Conventions de code

- **Nommage Java standard** : `PascalCase` classes, `camelCase` méthodes/variables, `UPPER_SNAKE_CASE` constantes
- Code Java ou Kotlin selon préférence du développeur (les deux peuvent coexister)
- Blocs `finally` pour garantir la fermeture des connexions réseau
- Tout objet partagé entre threads → **ThreadSafe** (synchronized ou classes thread-safe)
- Séparation stricte modèle/vue/réseau avant de coder (interfaces d'abord)

---

## 6. Barème (priorité décroissante)

1. Jouabilité en réseau
2. IA (3 stratégies minimum)
3. Animations
4. Chat (salon + partie)
5. Jouabilité en local

> Les parties en **rouge** dans le sujet sont des **extensions** (1/3 de la note) : protocole binaire, logs fichiers, UDP, algos de labyrinthe supplémentaires.

---

## 7. Commandes Maven utiles

```bash
# Compiler le projet
mvn compile

# Lancer les tests
mvn test

# Construire un jar exécutable
mvn package

# Lancer le serveur (adapter selon le module)
mvn exec:java -pl server -Dexec.mainClass="fr.sae2026.s4.ajqmgabb.server.Main"

# Lancer le client
mvn exec:java -pl client -Dexec.mainClass="fr.sae2026.s4.ajqmgabb.client.Main"
```

---

## 8. Recommandations importantes

- Définir les **interfaces** Client-Serveur et Modèle-Vue **avant** de coder les implémentations.
- Ne pas bloquer le thread JavaFX (Application Thread) : déléguer les opérations réseau au thread secondaire.
- Le `NetworkManager` est le seul point d'entrée des messages serveur côté client.
- Tester la **synchronisation** des threads dès le début (les bugs de concurrence sont difficiles à reproduire).
- Consulter `MEMORY.md` pour les décisions d'architecture prises par l'équipe.
