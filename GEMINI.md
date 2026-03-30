# SAÉ 4 — Bomberman réseau temps réel
## Contexte Gemini

> **Université de Caen Normandie — BUT Informatique 2025-2026**
> Groupe : `fr.sae2026.s4.ajqmgabb`

---

## Projet

Tu aides à développer un **clone de Bomberman multijoueur en réseau et temps réel**, en **Java/Kotlin + JavaFX**.

Le jeu se joue dans un labyrinthe 2D parfait (chaque case accessible depuis n'importe quelle autre). Les joueurs posent des bombes pour éliminer leurs adversaires. Objectif : être le dernier survivant.

Deux modes de jeu :
- **Hors ligne** : contre des IA (configurer taille carte + nombre d'ennemis)
- **En ligne** : multijoueur via TCP, avec gestion de lobbies

---

## Architecture — 3 modules Maven

### `common` — Code partagé
Contient tout ce qui est utilisé à la fois par le client et le serveur :
- **Modèle** : `Player`, `Bomb`, `Explosion`, `Cell`, `Maze`
- **Protocole réseau** : une classe Java par type de message, toutes issues d'une même interface. Sérialisation **binaire** (pas JSON/XML).
- **DTOs** : `InitDTO` (complet) au démarrage de partie + DTOs légers pour les mises à jour (ex : seulement `id`, `x`, `y`)
- **Logger** (Singleton) : affichage console + écriture en fichier via pattern **Chaîne de responsabilité**
- **Génération de labyrinthe** (pattern Fabrique) : algorithme d'exploration exhaustive + fusion aléatoire de chemin

### `server` — Logique serveur
- `ServerSocket` → boucle infinie → `ClientHandler extends Thread` (un par client)
- Collection de `ClientHandler` : **thread-safe** (`Collections.synchronizedList` ou `synchronized`)
- Routage des messages : pattern **Commande** (pas de if/else géant)
- Gestion des salons : rejoindre, chat, prêt, compte à rebours, lancement
- Initialisation partie : broadcast + ACK de chaque client (timeout si nécessaire)
- Boucle de jeu : **60 itérations/seconde** dans un thread par partie
- **3 stratégies d'IA minimum** (ex : agressive, survie, équilibrée)

### `client` — Interface JavaFX
- Chaque écran = 1 fichier `.fxml` + 1 contrôleur
- `NetworkManager` **Singleton** : reçoit tous les messages du serveur, notifie les contrôleurs (pattern **Observateur**)
- Thread secondaire permanent pour écouter le serveur
- Rendu via `Canvas` JavaFX avec sprites animés (cycle d'images)
- Modèle client étendu : index sprite courant, `update()` redéfinie pour avancer l'animation
- **Threshold** : écart position réelle/calculée < seuil → glissement fluide, sinon téléportation

---

## Design Patterns requis

| Pattern | Emplacement |
|---|---|
| Singleton | `Logger`, `NetworkManager` |
| Fabrique | Génération de labyrinthe |
| Observateur | `NetworkManager` → contrôleurs |
| Commande | Routage messages serveur |
| Chaîne de responsabilité | Logger (extension) |
| Décorateur | Entités client (données visuelles) vs serveur |

---

## Protocole réseau

- **TCP** pour tout ce qui demande de la fiabilité (chat, événements de jeu, clavier)
- **UDP** (extension) pour les positions des joueurs (fraîcheur prioritaire)
  - Ignorer les paquets UDP dont le numéro de frame est inférieur au frame courant
  - Chaque paquet UDP contient un ID client unique (non diffusé aux autres)
- Format : **binaire** uniquement (pas de JSON ou XML)

---

## Conventions

- **Java standard** : `PascalCase` classes, `camelCase` méthodes/champs, `UPPER_SNAKE_CASE` constantes
- Java et Kotlin peuvent coexister dans le même projet
- Blocs `finally` pour toute fermeture de connexion réseau
- Tout objet partagé entre threads doit être **thread-safe**
- Définir les interfaces Réseau et Modèle-Vue **avant** d'implémenter

---

## Priorités de développement (barème)

1. Jouabilité réseau (priorité absolue)
2. IA (3 stratégies minimum)
3. Animations JavaFX
4. Chat (lobby + partie)
5. Jouabilité locale

> Les **extensions** (en rouge dans le sujet) représentent 1/3 de la note : protocole binaire, logs fichiers, UDP, algorithmes de labyrinthe supplémentaires.

---

## Ce qu'il faut éviter

- Bloquer le thread JavaFX (Application Thread) avec des opérations réseau
- Accéder à des ressources partagées sans synchronisation
- Utiliser des if/else en cascade pour router les messages réseau
- Envoyer des objets "métier" complets à chaque mise à jour (utiliser des DTOs légers)
- Transporter les données en JSON/XML (utiliser la sérialisation binaire)

---

## Ressources utiles dans le projet

- `MEMORY.md` : décisions d'architecture de l'équipe, état d'avancement, patterns choisis
- `CLAUDE.md` : mêmes informations, formatées pour Claude Code
- `SAE_4_2026.pdf` : sujet complet (source de vérité)
