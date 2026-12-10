# DailyTrip

[Version française](README.fr.md)

DailyTrip is a web app to plan a day out: you pick a restaurant or an activity for each part of the day (morning, lunch, afternoon, dinner, evening), and the app shows the route on a map with walking times. An AI model (Llama 3.2 3B) can suggest activities or fill an empty slot with something close to the rest of your day.

This was a school team project, built in a very short time. The result is not the app we had in mind at the start: several features are incomplete and the interface is basic. The interesting part is the AI integration. The model does not go through an external API like ChatGPT: it runs directly on our server, and the Java back-end queries it to generate suggestions that fit the day's program.

I worked mostly on the Vue.js front-end and on the back-end API, and helped a bit with the AI integration. I also did the deployment afterwards.

Demo: https://dailytrip-anais.vercel.app

The model runs on our own server without a GPU, so AI suggestions are slow (between 10 and 45 seconds). If the server was asleep, the first load can take a few minutes.

## Stack

- Front-end: Vue 3, TypeScript, Vite, Bootstrap, Leaflet
- Back-end: Java 25, Spring Boot, jOOQ, H2
- AI: Llama 3.2 3B Instruct with llama.cpp
- APIs: OpenRouteService (walking routes, geocoding), OpenStreetMap (map)
- Hosting: Vercel (front), Hugging Face Spaces with Docker (back + model)

## Running it locally

Back-end (Java 25):

```bash
cd back
export OPENROUTE_API_KEY=your_key   # optional, without it walking times are estimated
./mvnw spring-boot:run
```

The first start downloads the model (about 2 GB) and fills the database, so it takes a few minutes. The `llama-cli` binaries in the repo only work on Linux x86-64. On Mac or Windows, use Docker:

```bash
docker build -t dailytrip-back deploy/huggingface
docker run -p 8080:7860 -e OPENROUTE_API_KEY=your_key dailytrip-back
```

Front-end (Node 20.19+):

```bash
cd front
npm install
npm run dev
```

The front-end calls `http://localhost:8080/api` by default. For another back-end, set `VITE_API_URL`.

## Known limitations

- The AI is slow on CPU. A GPU or a smaller model would help.
- The database is rebuilt every time the server restarts.
- Sharing a program by link and PDF export are not finished.

More details in the [technical documentation](Documentation%20Technique.pdf) and the [user guide](documentationUtilisateur.pdf) (in French).
