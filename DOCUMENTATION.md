# Documentation — Crypto Alert Service

## 1. Vue d'ensemble

**Crypto Alert Service** est une application Spring Boot 3.4.3 (Java 21) qui permet de :

- **Consulter les prix** d'actifs financiers (cryptomonnaies et actions boursières) en temps réel.
- **Créer des alertes de prix** qui se déclenchent automatiquement lorsqu'un seuil est atteint.
- **Recevoir des notifications Telegram** dès qu'une alerte est déclenchée.

L'application est construite sur une architecture **DDD (Domain-Driven Design)** couplée à **Spring Modulith** pour garantir une séparation claire des responsabilités entre les modules.

---

## 2. Architecture & Modules

L'application est organisée en **deux modules métier** principaux, plus un module **shared** pour les préoccupations transverses :

```
com.example.cryptoalert
├── LauncherApplication.java          # Point d'entrée
├── shared/                            # Préoccupations transverses
│   ├── config/
│   │   ├── OpenApiConfig.java         # Configuration Swagger/OpenAPI
│   │   └── RestClientConfig.java      # Configuration des clients HTTP
│   └── exception/
│       ├── BusinessException.java     # Exception métier
│       ├── ErrorCode.java             # Codes d'erreur
│       ├── ErrorResponse.java         # Réponse d'erreur standardisée
│       └── GlobalExceptionHandler.java # Handler global des exceptions
├── tracker/                           # Module 1 : Suivi des prix
│   ├── api/
│   │   ├── PriceController.java       # REST Controller
│   │   └── PriceTrackerService.java   # Service applicatif
│   ├── domain/
│   │   ├── model/
│   │   │   ├── AssetPrice.java        # Agrégat DDD (prix d'un actif)
│   │   │   └── AssetType.java         # Enum : CRYPTO / STOCK
│   │   ├── factory/
│   │   │   └── AssetPriceFactory.java # Factory de création d'AssetPrice
│   │   └── ports/
│   │       └── AssetClient.java       # Interface (port) pour les clients externes
│   └── infrastructure/
│       ├── cache/
│       │   └── RedisPriceRepository.java # Cache Redis (Cache-Aside)
│       └── client/
│           ├── CoinGeckoRestClient.java  # Client CoinGecko (cryptos)
│           └── AlphaVantageRestClient.java # Client Alpha Vantage (actions)
└── notification/                      # Module 2 : Alertes & Notifications
    ├── api/
    │   ├── AlertController.java       # REST Controller
    │   ├── AlertService.java          # Service applicatif (CRUD + polling)
    │   ├── Alert.java                 # Entité domaine (alerte)
    │   ├── AlertDirection.java        # Enum : ABOVE / BELOW
    │   ├── AlertRequest.java          # DTO de création
    │   └── AlertResponse.java         # DTO de réponse
    └── infrastructure/
        ├── InMemoryAlertRepository.java # Stockage en mémoire des alertes
        └── TelegramClient.java         # Client d'envoi de messages Telegram
```

---

## 3. Stack Technique

| Composant | Technologie | Rôle |
|-----------|-------------|------|
| **Runtime** | Java 21 | Langage de développement |
| **Framework** | Spring Boot 3.4.3 | Cadre d'application |
| **Architecture** | DDD + Spring Modulith | Organisation modulaire |
| **API REST** | Spring Web | Exposition des endpoints |
| **Cache** | Redis | Cache-Aside des prix (TTL 60s) |
| **Clients HTTP** | RestClient (Java 21) | Appels vers CoinGecko & Alpha Vantage |
| **Résilience** | Resilience4j | Rate Limiting + Circuit Breaker |
| **Notifications** | Telegram Bot API | Envoi des alertes |
| **Documentation API** | SpringDoc OpenAPI 2.7.0 (Swagger UI) | Documentation interactive |
| **Tests** | JUnit 5 + Spring Modulith Test | Tests unitaires et modulaires |
| **Build** | Maven | Gestion des dépendances et build |

---

## 4. Flux de Communication Global

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        CLIENT (Navigateur / Postman)                     │
└───────────────────────────────┬─────────────────────────────────────────┘
                                │
                                │ HTTP REST
                                ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                    CRYPTO ALERT SERVICE (Spring Boot)                    │
│  ┌──────────────────────────┐    ┌──────────────────────────────────┐  │
│  │   PriceController        │    │   AlertController                │  │
│  │   (GET /api/v1/prices)   │    │   (POST /api/v1/alerts)         │  │
│  └────────────┬─────────────┘    └─────────────┬────────────────────┘  │
│               │                                │                       │
│               ▼                                ▼                       │
│  ┌──────────────────────────┐    ┌──────────────────────────────────┐  │
│  │   PriceTrackerService    │    │   AlertService                   │  │
│  │   (Cache-Aside)          │    │   (CRUD + Polling @Scheduled)    │  │
│  └────────────┬─────────────┘    └─────────────┬────────────────────┘  │
│               │                                │                       │
│    ┌──────────┴──────────┐                     │                       │
│    │                     │                     │                       │
│    ▼                     ▼                     ▼                       │
│  ┌─────────────┐  ┌──────────────────┐  ┌──────────────────────────┐  │
│  │   Redis     │  │  AssetClient     │  │  TelegramClient          │  │
│  │   (Cache)   │  │  (Port)          │  │  (Notifications)         │  │
│  └─────────────┘  └────────┬─────────┘  └──────────────────────────┘  │
│                            │                                          │
│              ┌─────────────┼─────────────┐                            │
│              │             │             │                            │
│              ▼             ▼             ▼                            │
│     ┌──────────────┐ ┌──────────────┐ ┌──────────────┐               │
│     │ CoinGecko    │ │ Alpha        │ │ Telegram     │               │
│     │ REST API     │ │ Vantage      │ │ Bot API      │               │
│     │ (Cryptos)    │ │ REST API     │ │              │               │
│     │              │ │ (Actions)    │ │              │               │
│     └──────────────┘ └──────────────┘ └──────────────┘               │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 5. Flux Détaillé par Cas d'Usage

### 5.1 Consultation de Prix (GET /api/v1/prices)

```
Client → PriceController.getPrice(assetId, assetType)
         │
         ▼
       PriceTrackerService.getPrice()
         │
         ├─► RedisPriceRepository.findById(assetId)
         │     │
         │     ├─► HIT  → Retourne le prix depuis le cache
         │     │
         │     └─► MISS ▼
         │           AssetClient.fetchPrice(assetId)
         │           │
         │           ├─► CoinGeckoRestClient (si CRYPTO)
         │           │     └─► https://api.coingecko.com/api/v3/...
         │           │
         │           └─► AlphaVantageRestClient (si STOCK)
         │                 └─► https://www.alphavantage.co/...
         │
         └─► RedisPriceRepository.save(assetPrice)
               └─► Stocke en cache (TTL 60s)
```

**Points clés :**
- Stratégie **Cache-Aside** : lecture Redis d'abord, puis API externe en cas de miss.
- Les clients externes sont protégés par **Resilience4j** (Rate Limiter + Circuit Breaker).
- Le `AssetClient` est un **port** (interface) implémenté par `CoinGeckoRestClient` et `AlphaVantageRestClient`.

### 5.2 Création d'Alerte (POST /api/v1/alerts)

```
Client → AlertController.createAlert(AlertRequest)
         │
         ▼
       AlertService.createAlert(request)
         │
         ├─► Création de l'entité Alert (avec UUID et timestamp)
         │
         ├─► InMemoryAlertRepository.save(alert)
         │
         └─► Retourne AlertResponse (201 Created)
```

**Points clés :**
- L'alerte est stockée **en mémoire** (`InMemoryAlertRepository`).
- L'alerte contient : `assetId`, `assetType`, `thresholdPrice`, `direction` (ABOVE/BELOW), `telegramChatId`.

### 5.3 Vérification Périodique des Alertes (Polling)

```
┌─────────────────────────────────────────────────────────────┐
│  AlertService.checkAllAlerts()  [@Scheduled - 1 minute]     │
└─────────────────────────────┬───────────────────────────────┘
                              │
                              ▼
                    Pour chaque alerte active :
                              │
                              ├─► Vérifie le cooldown (Redis)
                              │     └─► Si cooldown actif → skip
                              │
                              ├─► PriceTrackerService.getPrice(assetId, assetType)
                              │     └─► (Cache-Aside vers CoinGecko/Alpha Vantage)
                              │
                              ├─► alert.shouldTrigger(currentPrice)
                              │     └─► Compare prix vs seuil (ABOVE/BELOW)
                              │
                              └─► Si déclenché :
                                    ├─► TelegramClient.sendPriceAlert(chatId, ...)
                                    └─► RedisPriceRepository.setCooldown(alertId, 60min)
```

**Points clés :**
- Le polling est déclenché par `@Scheduled` (intervalle configurable : `app.alert.polling-interval-ms`).
- Un **cooldown anti-spam** de 60 minutes (configurable) est stocké dans Redis pour éviter les notifications répétées.
- La vérification du seuil se fait via `Alert.shouldTrigger()`.

---

## 6. Documentation Swagger / OpenAPI

### 6.1 Accès à la Documentation Interactive

Une fois l'application démarrée, la documentation Swagger UI est accessible à :

```
http://localhost:8080/swagger-ui.html
http://localhost:8080/swagger-ui/index.html
```

Le fichier OpenAPI JSON est disponible à :

```
http://localhost:8080/v3/api-docs
```

### 6.2 Dépendances Ajoutées

La dépendance suivante a été ajoutée dans [`pom.xml`](pom.xml:79) :

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.7.0</version>
</dependency>
```

### 6.3 Configuration OpenAPI

La classe [`OpenApiConfig.java`](src/main/java/com/example/cryptoalert/shared/config/OpenApiConfig.java) configure les métadonnées de l'API :

- **Titre** : Crypto Alert Service API
- **Description** : API REST du service de comparaison de prix crypto/actions avec alertes Telegram
- **Version** : 1.0.0
- **Contact** : Équipe Crypto Alert

### 6.4 Annotations Swagger sur les Endpoints

Les annotations Swagger ont été ajoutées sur :

| Fichier | Élément documenté |
|---------|-------------------|
| [`PriceController.java`](src/main/java/com/example/cryptoalert/tracker/api/PriceController.java) | `@Tag`, `@Operation`, `@Parameter`, `@ApiResponse` sur chaque endpoint |
| [`AlertController.java`](src/main/java/com/example/cryptoalert/notification/api/AlertController.java) | `@Tag`, `@Operation`, `@Parameter`, `@ApiResponse` sur chaque endpoint |
| [`AlertRequest.java`](src/main/java/com/example/cryptoalert/notification/api/AlertRequest.java) | `@Schema` sur chaque champ |
| [`AlertResponse.java`](src/main/java/com/example/cryptoalert/notification/api/AlertResponse.java) | `@Schema` sur chaque champ |
| [`Alert.java`](src/main/java/com/example/cryptoalert/notification/api/Alert.java) | `@Schema` sur chaque champ |
| [`AssetPrice.java`](src/main/java/com/example/cryptoalert/tracker/domain/model/AssetPrice.java) | `@Schema` sur chaque champ |
| [`AssetType.java`](src/main/java/com/example/cryptoalert/tracker/domain/model/AssetType.java) | `@Schema` |
| [`AlertDirection.java`](src/main/java/com/example/cryptoalert/notification/api/AlertDirection.java) | `@Schema` |

---

## 7. Endpoints API

### 7.1 Module Tracker — Prix

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| `GET` | `/api/v1/prices/{assetType}/{assetId}` | Récupérer le prix d'un actif |
| `GET` | `/api/v1/prices/{assetType}?ids=a,b,c` | Récupérer plusieurs prix en batch |
| `POST` | `/api/v1/prices/{assetType}/{assetId}/refresh` | Forcer le rafraîchissement (bypass cache) |

**Exemples :**
```bash
# Prix du Bitcoin
GET /api/v1/prices/CRYPTO/bitcoin

# Prix d'Apple et Tesla
GET /api/v1/prices/STOCK?ids=AAPL,TSLA

# Forcer le refresh du prix Ethereum
POST /api/v1/prices/CRYPTO/ethereum/refresh
```

### 7.2 Module Notification — Alertes

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| `POST` | `/api/v1/alerts` | Créer une alerte |
| `GET` | `/api/v1/alerts` | Lister toutes les alertes |
| `DELETE` | `/api/v1/alerts/{alertId}/deactivate` | Désactiver une alerte |
| `DELETE` | `/api/v1/alerts/{alertId}` | Supprimer une alerte |

**Exemple de création d'alerte :**
```bash
POST /api/v1/alerts
Content-Type: application/json

{
  "assetId": "bitcoin",
  "assetType": "CRYPTO",
  "thresholdPrice": 50000.00,
  "direction": "ABOVE",
  "telegramChatId": "123456789"
}
```

---

## 8. Configuration & Déploiement

### 8.1 Variables d'Environnement

Les secrets et paramètres sensibles sont injectés via variables d'environnement (voir [`.env.example`](.env.example)) :

| Variable | Description | Défaut |
|----------|-------------|--------|
| `SERVER_PORT` | Port du serveur | `8080` |
| `REDIS_HOST` | Hôte Redis | `localhost` |
| `REDIS_PORT` | Port Redis | `6379` |
| `COINGECKO_API_KEY` | Clé API CoinGecko (optionnel pour plan gratuit) | `vide` |
| `ALPHAVANTAGE_API_KEY` | Clé API Alpha Vantage | `demo` |
| `TELEGRAM_BOT_TOKEN` | Token du bot Telegram (obligatoire) | `CHANGE_ME` |

### 8.2 Démarrage avec Docker Compose

```bash
# Démarrer Redis + l'application
docker-compose up --build

# Ou en mode détaché
docker-compose up -d --build
```

### 8.3 Démarrage en Local (sans Docker)

```bash
# 1. Démarrer Redis
docker run -d -p 6379:6379 redis:alpine

# 2. Lancer l'application
./mvnw spring-boot:run
```

---

## 9. Résilience & Performance

### 9.1 Rate Limiting (Resilience4j)

| Instance | Limite | Période |
|----------|--------|---------|
| `coinGecko` | 28 requêtes | 60 secondes |
| `alphaVantage` | 4 requêtes | 60 secondes |

### 9.2 Circuit Breaker

| Instance | Taille fenêtre | Seuil d'échec | Temps d'ouverture |
|----------|---------------|----------------|-------------------|
| `coinGecko` | 10 appels | 50% | 30 secondes |
| `alphaVantage` | 10 appels | 50% | 60 secondes |

### 9.3 Cache Redis

- **TTL général** : 60 secondes
- **TTL prix** : 60 secondes
- **Stratégie** : Cache-Aside (lecture puis écriture en cas de miss)

---

## 10. Tests

Les tests sont situés dans [`src/test/`](src/test/) :

| Classe | Type | Description |
|--------|------|-------------|
| `PriceTrackerServiceTest` | Unitaire | Tests du service de suivi des prix |
| `AlertServiceTest` | Unitaire | Tests du service d'alertes |
| `ModularityTest` | Modulaire | Vérifie la structure des modules Spring Modulith |

---

## 11. Arborescence Complète du Projet

```
crypto-alert-service/
├── .env.example                    # Variables d'environnement exemple
├── .gitignore
├── Dockerfile                      # Image Docker de l'application
├── docker-compose.yml              # Orchestration Redis + App
├── pom.xml                         # Dépendances Maven
├── README.md                       # Documentation existante
├── DOCUMENTATION.md                # Ce fichier
└── src/
    ├── main/
    │   ├── java/com/example/cryptoalert/
    │   │   ├── LauncherApplication.java
    │   │   ├── shared/
    │   │   │   ├── config/
    │   │   │   │   ├── OpenApiConfig.java
    │   │   │   │   └── RestClientConfig.java
    │   │   │   └── exception/
    │   │   │       ├── BusinessException.java
    │   │   │       ├── ErrorCode.java
    │   │   │       ├── ErrorResponse.java
    │   │   │       └── GlobalExceptionHandler.java
    │   │   ├── tracker/
    │   │   │   ├── api/
    │   │   │   │   ├── PriceController.java
    │   │   │   │   └── PriceTrackerService.java
    │   │   │   ├── domain/
    │   │   │   │   ├── factory/
    │   │   │   │   │   └── AssetPriceFactory.java
    │   │   │   │   ├── model/
    │   │   │   │   │   ├── AssetPrice.java
    │   │   │   │   │   └── AssetType.java
    │   │   │   │   └── ports/
    │   │   │   │       └── AssetClient.java
    │   │   │   └── infrastructure/
    │   │   │       ├── cache/
    │   │   │       │   └── RedisPriceRepository.java
    │   │   │       └── client/
    │   │   │           ├── CoinGeckoRestClient.java
    │   │   │           └── AlphaVantageRestClient.java
    │   │   └── notification/
    │   │       ├── api/
    │   │       │   ├── Alert.java
    │   │       │   ├── AlertController.java
    │   │       │   ├── AlertDirection.java
    │   │       │   ├── AlertRequest.java
    │   │       │   ├── AlertResponse.java
    │   │       │   └── AlertService.java
    │   │       └── infrastructure/
    │   │           ├── InMemoryAlertRepository.java
    │   │           └── TelegramClient.java
    │   └── resources/
    │       └── application.yml
    └── test/
        └── java/com/example/cryptoalert/
            ├── tracker/
            │   ├── ModularityTest.java
            │   └── PriceTrackerServiceTest.java
            └── notification/
                └── AlertServiceTest.java
```

---

## 12. Schéma d'Architecture Hexagonale (Ports & Adapters)

```
                    ┌──────────────────────────────────────┐
                    │         Application Spring Boot       │
                    │                                      │
  ┌─────────────┐   │  ┌─────────────┐    ┌─────────────┐  │
  │   Client     │──►│  │ Controller  │───►│   Service   │  │
  │   HTTP       │   │  │ (Entrée)    │    │ (Application)│  │
  └─────────────┘   │  └─────────────┘    └──────┬──────┘  │
                    │                            │          │
                    │  ┌─────────────┐            │          │
                    │  │   Port      │◄───────────┘          │
                    │  │ (Interface) │                        │
                    │  └──────┬──────┘                        │
                    │         │                               │
                    │  ┌──────┴──────────────────────────┐   │
                    │  │         Adapter                  │   │
                    │  │  (Implémentation concrète)       │   │
                    │  └──────┬──────────────────────────┘   │
                    │         │                               │
                    │  ┌──────┴──────┐    ┌─────────────┐   │
                    │  │   Redis     │    │  Telegram   │   │
                    │  │  (Cache)    │    │   Client    │   │
                    │  └─────────────┘    └─────────────┘   │
                    │                                      │
                    │  ┌─────────────┐    ┌─────────────┐   │
                    │  │  CoinGecko  │    │   Alpha     │   │
                    │  │   Client    │    │  Vantage    │   │
                    │  └─────────────┘    └─────────────┘   │
                    └──────────────────────────────────────┘
```

---

## 13. Points d'Attention

1. **Stockage en mémoire** : Les alertes sont stockées en mémoire (`InMemoryAlertRepository`). En cas de redémarrage, toutes les alertes sont perdues. Pour la production, il faudrait utiliser une base de données persistante (PostgreSQL, etc.).

2. **Token Telegram** : Le token du bot Telegram est obligatoire. Sans lui, les notifications ne fonctionneront pas.

3. **Clés API externes** : CoinGecko fonctionne sans clé (plan gratuit avec limites). Alpha Vantage nécessite une clé (même la clé "demo" a des limites strictes).

4. **Rate Limiting** : Les limites sont configurées pour respecter les quotas gratuits des APIs externes. En production avec des clés payantes, ces valeurs peuvent être augmentées.

5. **Sécurité** : Les messages d'erreur bruts ne sont jamais exposés au client (`server.error.include-message: never`).

---

*Document généré le 5 juin 2026 — Crypto Alert Service v1.0.0*
