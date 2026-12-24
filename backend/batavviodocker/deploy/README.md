# Deploy produzione Activity Manager

Flusso che usavi a mano, automatizzato:

1. Commit su **main** (lo fai tu)
2. Merge **main → production** (+ push)
3. `docker compose` **build** dell’immagine Hub
4. **push** su Docker Hub
5. Sul VPS: `docker compose pull` + `up -d` **solo** quel servizio (repliche `-1`/`-2`)

## Prima di aggiornare un'installazione esistente

Conserva una copia cifrata dei file di configurazione e dei certificati. Verifica uno snapshot di Elasticsearch, esporta le definizioni di RabbitMQ e proteggi i dati del broker. Tieni i segreti fuori dal repository. Sul server limita la lettura del file `.env` all'account di deploy.

* Prima di ricreare RabbitMQ, registra il nome del nodo e il volume montato su `/var/lib/rabbitmq`. Per riutilizzare un volume Docker esistente imposta `RABBITMQ_NODE_HOSTNAME` con l'hostname originale del container, `RABBITMQ_DATA_VOLUME` con il nome del volume e `RABBITMQ_VOLUME_EXTERNAL=true`. Con una directory montata dall'host o un nome di nodo personalizzato occorre adattare la configurazione prima di procedere. Mantieni i dati fino al termine delle verifiche.
* Usa `RABBITMQ_USER` e `RABBITMQ_PASSWORD` per l'utenza del broker. Per Elasticsearch imposta `ELASTIC_PASSWORD` per l'account, `ELASTIC_HTTP_KEYSTORE_PASSWORD` per il keystore del server e `ELASTIC_BUNDLE_PASSWORD` per il truststore dei client. Su nodi già inizializzati ogni cambio di password va eseguito anche nel servizio corrispondente. Mantieni la stessa catena TLS durante la rotazione dei segreti.
* Verifica con `docker compose config --quiet`. Evita di stampare la configurazione risolta. Aggiorna i servizi con un piano di ripristino e verifica nodo, code, consumatori, indice, autenticazione e repliche. Il controllo HTTP di Elasticsearch verifica TLS e la richiesta di autenticazione. Verifica anche lo stato del cluster con una richiesta autenticata.
* Il deploy di un singolo servizio presuppone che le sue dipendenze siano già avviate. Se il pull fallisce, lo script termina prima della ricreazione. A fine operazione confronta gli ID delle immagini dei container con quelli del manifest pubblicato.

## Setup una tantum

```bat
copy config.bat.example config.bat
notepad config.bat
```

Imposta almeno:

- `DEPLOY_HOST` / `DEPLOY_USER` / `DEPLOY_PATH` (es. `/root/app/backend`)
- `DEPLOY_COMPOSE_FILE=docker-compose.yml` — **solo sul VPS** (lì non esiste `docker-compose.prod.yml`)
- Preferibile: chiave SSH in `DEPLOY_SSH_KEY` (evita password in chiaro)

Build locale: sempre `backend\docker-compose.prod.yml` (identico a `prod\REBUILD-*.BAT`), indipendente da `DEPLOY_COMPOSE_FILE`.
Sul VPS: `pull` + `up` con `docker-compose.yml`. Il comando remoto usa `;` al posto di `&&` così Windows non esegue `docker compose` in locale.

`config.bat` è in `.gitignore`.

## Comandi

| Script | Cosa aggiorna |
|--------|----------------|
| `DEPLOY-FRONTEND.BAT` | solo frontend |
| `DEPLOY-ACTIVITY.BAT` | activity-service |
| `DEPLOY-AUTH.BAT` | auth-service |
| `DEPLOY-NOTIFICATION.BAT` | notification-service |
| `DEPLOY-IMAGE.BAT` | image-service |
| `DEPLOY-USERPOINT.BAT` | user-point-service |
| `DEPLOY-ALL-SERVICES.BAT` | tutti i microservizi (no frontend) |
| `DEPLOY-ALL-SERVICES-AND-FRONTEND.BAT` | tutto |

Skip parziali:

```bat
set DEPLOY_SKIP_GIT=1
set DEPLOY_SKIP_BUILD=1
set DEPLOY_SKIP_PUSH=1
set DEPLOY_SKIP_SERVER=1
DEPLOY-FRONTEND.BAT
```

Build veloce con cache Docker: `DEPLOY_USE_CACHE=1` (default in `config.bat.example`).

## Nota

Gli script **non avviano** i container sulla macchina di build: solo build+push, poi aggiornano il server. Per rebuild locale usa ancora `prod\REBUILD-*.BAT`.
