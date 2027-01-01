# Vidéo de démonstration MeetMe

Préparer un émulateur connecté au backend, un compte de démonstration, deux personnages aux tempéraments différents et la clé Gemini côté serveur. Garder à portée de main la page des releases GitHub. Durée visée · environ 4 minutes.

| Temps | À l’écran | Texte oral |
| --- | --- | --- |
| 0:00–0:30 | Lancer MeetMe et ouvrir la connexion. | « MeetMe est ma version personnalisée de KoMeet pour le TD3 MAD-AI. J’ai conservé la découverte et les préférences du TP2, et j’ai ajouté des conversations avec les personnages favoris. » |
| 0:30–1:05 | Se connecter. Présenter deux portraits, les centres d’intérêt et les biographies, puis ajouter les personnages aux favoris. | « Chaque personnage possède un portrait original généré avec ImageGen et un caractère attribué en Kotlin. Le ton, la biographie et les activités servent de base à la conversation. » |
| 1:05–2:00 | Écrire au premier personnage. Donner un détail inhabituel, puis poser une question qui s’y réfère. | « L’application envoie mon message au serveur Ktor. Le serveur appelle Gemini avec le profil du personnage et les vingt derniers messages au maximum. Je lui ai donné un détail au premier tour et je peux maintenant voir s’il le reprend. » |
| 2:00–2:40 | Discuter du même thème avec le second personnage. Ouvrir l’onglet Messages. | « Le deuxième personnage répond avec son propre style. Les conversations sont liées à mon compte et les historiques sont distincts. » |
| 2:40–3:15 | Fermer et rouvrir l’application. Retrouver la première conversation. Ouvrir les préférences et changer un filtre. | « SQLite conserve les échanges après la fermeture de l’application. Les préférences s’appliquent à la découverte. L’interface utilise Compose, Koin et Navigation 3, avec un thème adapté au mode sombre. » |
| 3:15–4:00 | Afficher les releases tp2 et tp3, puis les tags TP2 et TP3. Montrer le README. | « Le même dépôt conserve la version TP2 et la version MeetMe TP3. Le README décrit l’installation, les routes et les tests. » |

Exemple de premier tour · « Le dimanche, je marche sur la Lune avec un appareil argentique. » Relance · « Tu te souviens du jour et de l’endroit ? » Pour le second personnage, ouvrir un nouveau sujet compatible avec son profil pour faire ressortir son vocabulaire et son ton.
