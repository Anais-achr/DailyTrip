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
RUN apt-get update && apt-get install -y --no-install-recommends libgomp1 libvulkan1 curl ca-certificates \
    && rm -rf /var/lib/apt/lists/*

# llama-server : le serveur HTTP officiel de llama.cpp. Il garde le modèle chargé en mémoire
# (pas de rechargement à chaque question). Version figée + vérification de l'empreinte SHA-256,
# pour être sûr de toujours installer exactement le même fichier, non modifié.
ARG LLAMA_VERSION=b13132
ARG LLAMA_SHA256=881768c96a88784bfd9e90e68855612ab3929a03c2e58c80b5492fa396588529
RUN curl -fL -o /tmp/llama.tgz "https://github.com/ggml-org/llama.cpp/releases/download/${LLAMA_VERSION}/llama-${LLAMA_VERSION}-bin-ubuntu-x64.tar.gz" \
    && echo "${LLAMA_SHA256}  /tmp/llama.tgz" | sha256sum -c - \
    && mkdir -p /opt/llama && tar xzf /tmp/llama.tgz -C /opt/llama --strip-components=1 \
    && rm /tmp/llama.tgz

# Hugging Face exécute le conteneur avec l'utilisateur uid 1000
RUN (id -u 1000 >/dev/null 2>&1 && userdel -r $(id -nu 1000) || true) && useradd -m -u 1000 user
USER user
ENV HOME=/home/user \
    PORT=7860 \
    DAILYTRIP_GPU_LAYERS=0 \
    DAILYTRIP_LLAMA_SERVER_URL=http://127.0.0.1:8081

# Modèle téléchargé au build pour éviter ~2 Go de téléchargement à chaque démarrage
RUN mkdir -p $HOME/.dailytrip/models && curl -fL -o $HOME/.dailytrip/models/Llama-3.2-3B-Instruct-Q4_K_M.gguf \
    "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf?download=true"

COPY --from=build --chown=user /app.jar $HOME/app.jar
WORKDIR $HOME
EXPOSE 7860
# Au démarrage : on lance llama-server en arrière-plan (&), accessible seulement depuis le conteneur
# (127.0.0.1), puis le back Java. "exec" fait de Java le process principal du conteneur.
CMD ["sh", "-c", "LD_LIBRARY_PATH=/opt/llama /opt/llama/llama-server -m $HOME/.dailytrip/models/Llama-3.2-3B-Instruct-Q4_K_M.gguf --host 127.0.0.1 --port 8081 -c 4096 -np 1 ${DAILYTRIP_LLM_THREADS:+-t $DAILYTRIP_LLM_THREADS} & exec java -Xmx4g -jar app.jar"]
