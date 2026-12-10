# DailyTrip

[English version](README.md)

DailyTrip est une application web pour organiser une journée : on choisit un restaurant ou une activité pour chaque moment (matin, déjeuner, après-midi, dîner, soirée), et l'appli affiche le parcours sur une carte avec les temps de trajet à pied. Un modèle d'IA (Llama 3.2 3B) peut proposer des activités ou compléter un créneau vide avec quelque chose de proche du reste de la journée.

C'est un projet d'école fait en équipe, en très peu de temps. Le résultat n'est pas l'application qu'on avait imaginée au départ : plusieurs fonctionnalités sont incomplètes et l'interface reste basique. La partie intéressante, c'est l'intégration de l'IA. Le modèle ne passe pas par une API externe comme ChatGPT : il tourne directement sur notre serveur, et le back en Java l'interroge pour générer des suggestions adaptées au programme de la journée.

J'ai surtout travaillé sur le front en Vue.js et sur l'API du back, et j'ai un peu participé à l'intégration de l'IA. J'ai aussi fait la mise en ligne ensuite.

Démo : https://dailytrip-anais.vercel.app

Le modèle tourne sur notre propre serveur sans GPU, donc les suggestions de l'IA sont lentes (entre 10 et 45 secondes). Si le serveur était en veille, le premier chargement peut prendre quelques minutes.

## Stack

- Front : Vue 3, TypeScript, Vite, Bootstrap, Leaflet
- Back : Java 25, Spring Boot, jOOQ, H2
- IA : Llama 3.2 3B Instruct avec llama.cpp
- API : OpenRouteService (trajets à pied, géocodage), OpenStreetMap (carte)
- Hébergement : Vercel (front), Hugging Face Spaces avec Docker (back + modèle)

## Lancer le projet

Back (Java 25) :

```bash
cd back
export OPENROUTE_API_KEY=ta_cle   # facultatif, sans clé les temps de trajet sont estimés
./mvnw spring-boot:run
```

Le premier démarrage télécharge le modèle (environ 2 Go) et remplit la base, donc ça prend quelques minutes. Les binaires `llama-cli` du repo ne marchent que sous Linux x86-64. Sur Mac ou Windows, il faut passer par Docker :

```bash
docker build -t dailytrip-back deploy/huggingface
docker run -p 8080:7860 -e OPENROUTE_API_KEY=ta_cle dailytrip-back
```

Front (Node 20.19+) :

```bash
cd front
npm install
npm run dev
```

Par défaut, le front appelle `http://localhost:8080/api`. Pour un autre back, il faut définir `VITE_API_URL`.

## Limites

- L'IA est lente sur CPU. Un GPU ou un modèle plus petit aiderait.
- La base de données est reconstruite à chaque redémarrage du serveur.
- Le partage d'un programme par lien et l'export PDF ne sont pas terminés.

Plus de détails dans la [documentation technique](Documentation%20Technique.pdf) et le [guide utilisateur](documentationUtilisateur.pdf).
