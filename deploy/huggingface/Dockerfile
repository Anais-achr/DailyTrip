# Back-end DailyTrip (Spring Boot + Llama 3.2 3B exécuté en local via llama.cpp)
# Déployé sur un Hugging Face Space (Docker, CPU, 16 Go de RAM).

# ---------- Build ----------
FROM maven:3.9-eclipse-temurin-25 AS build
RUN apt-get update && apt-get install -y --no-install-recommends git && rm -rf /var/lib/apt/lists/*
ARG REPO=https://github.com/Anais-achr/DailyTrip.git
ARG BRANCH=main
RUN git clone --depth 1 --branch ${BRANCH} ${REPO} /src
WORKDIR /src/back
RUN mvn -q -DskipTests package && cp target/*.jar /app.jar

# ---------- Runtime ----------
# Ubuntu 24.04 : glibc >= 2.38 requise par llama-cli
FROM eclipse-temurin:25-jre
RUN apt-get update && apt-get install -y --no-install-recommends libgomp1 libvulkan1 curl \
    && rm -rf /var/lib/apt/lists/*

# Hugging Face exécute le conteneur avec l'utilisateur uid 1000
RUN (id -u 1000 >/dev/null 2>&1 && userdel -r $(id -nu 1000) || true) && useradd -m -u 1000 user
USER user
ENV HOME=/home/user \
    PORT=7860 \
    DAILYTRIP_GPU_LAYERS=0 \
    LD_LIBRARY_PATH=/home/user/.dailytrip/lib-llama

# Modèle téléchargé au build pour éviter ~2 Go de téléchargement à chaque démarrage
RUN mkdir -p $HOME/.dailytrip/models && curl -fL -o $HOME/.dailytrip/models/Llama-3.2-3B-Instruct-Q4_K_M.gguf \
    "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf?download=true"

COPY --from=build --chown=user /app.jar $HOME/app.jar
WORKDIR $HOME
EXPOSE 7860
CMD ["java", "-Xmx4g", "-jar", "app.jar"]
