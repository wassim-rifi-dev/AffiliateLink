# AffiliateLink

Plateforme d'affiliation Spring Boot (annonceurs, éditeurs, campagnes, clics, postbacks, commissions).

## Démarrage

1. Copier `.env.example` en `.env` et renseigner les valeurs (jamais commité).
2. Lancer l'application : `./mvnw spring-boot:run` (PostgreSQL est démarré par Docker Compose via `compose.dev.yaml`).

## Profils `dev` / `prod`

| Fichier | Contenu |
|---|---|
| `application.yaml` | Valeurs communes à tous les environnements (nom, Flyway, règles métier `affiliate.*`, fichier de log). |
| `application-dev.yaml` | Base PostgreSQL locale (Docker Compose), `ddl-auto=update`, `show-sql=true`, logs texte en DEBUG. |
| `application-prod.yaml` | Base fournie par variables d'environnement, Docker Compose désactivé, `ddl-auto=validate`, `show-sql=false`, logs JSON (format ECS) en INFO. |

Le profil se choisit avec la variable d'environnement `SPRING_PROFILES_ACTIVE` (à définir dans le shell ou sur la plateforme, pas dans `.env`) :

```bash
./mvnw spring-boot:run                                   # dev (profil par défaut)
SPRING_PROFILES_ACTIVE=prod java -jar target/affiliatelink-0.0.1-SNAPSHOT.jar
```

En `prod`, ces variables sont obligatoires en plus de `DB_PASSWORD` et `JWT_SECRET` :
`DB_URL`, `DB_USERNAME`, `AFFILIATE_LINK_BASE_URL`.

Avec `ddl-auto=validate`, Hibernate ne modifie jamais le schéma en production : il vérifie seulement que les entités
correspondent aux tables, et l'application refuse de démarrer sinon. Le schéma de production doit donc déjà exister.

## Docker Compose par profil

| Fichier | Profil | Contenu |
|---|---|---|
| `compose.dev.yaml` | `dev` | PostgreSQL seul (port `5432`). Démarré/arrêté automatiquement par Spring Boot (`spring.docker.compose.file`), l'application tourne sur la machine. |
| `compose.prod.yaml` | `prod` | Application construite depuis le `Dockerfile` (port `8080`, `SPRING_PROFILES_ACTIVE=prod`) + PostgreSQL non exposé, projet séparé `affiliatelink-prod`. |

```bash
docker compose -f compose.dev.yaml up -d             # base de dev seule (sinon lancée par spring-boot:run)
docker compose -f compose.prod.yaml up -d --build    # application + base en mode prod
```

Les deux lisent `.env` (`DB_PASSWORD`, `JWT_SECRET`, `ADMIN_*`) ; `compose.prod.yaml` exige aussi `AFFILIATE_LINK_BASE_URL`.
Sur une base prod vide, le schéma n'existe pas encore et `ddl-auto=validate` refuse de démarrer :
lancer une première fois avec `DB_DDL_AUTO=update docker compose -f compose.prod.yaml up -d --build`, puis sans.

## Secrets

Aucun secret n'est dans le dépôt. `DB_PASSWORD` et `JWT_SECRET` sont lus depuis l'environnement
(`${DB_PASSWORD}`, `${JWT_SECRET}`), **sans valeur par défaut** : si l'un manque, l'application ne démarre pas,
en `dev` comme en `prod`. `SecretsConfigTest` fait échouer le build si une valeur par défaut est ajoutée.

- En local : copier `.env.example` en `.env` (ignoré par Git) et le remplir.
- En prod : définir les variables sur la plateforme (ou dans le `.env` du serveur pour `compose.prod.yaml`).
- `JWT_SECRET` : au moins 32 octets, par ex. `openssl rand -base64 48`.
- Collection Postman : les identifiants admin viennent des variables `adminEmail` / `adminPassword` (vides dans le fichier).

## Configuration `affiliate.*`

Toutes les règles métier sont dans `src/main/resources/application.yaml`, sous `affiliate.*`.
Elles sont liées à des records `@ConfigurationProperties` validés au démarrage (`@Validated`) :
une valeur invalide empêche l'application de démarrer, avec le nom de la propriété en cause.
Changer une valeur ne demande pas de recompiler, un redémarrage suffit.

Toute propriété peut aussi être surchargée par variable d'environnement
(ex. `affiliate.attribution.window` → `AFFILIATE_ATTRIBUTION_WINDOW=7d`).

Les durées acceptent les unités `ms`, `s`, `m`, `h`, `d` (ex. `30d`, `24h`, `15m`, `60s`).

| Propriété | Type | Défaut | Contrainte | Description |
|---|---|---|---|---|
| `affiliate.attribution.window` | Duration | `30d` | non nulle, > 0 | Un postback n'est attribué à un clic que s'il arrive dans ce délai après le clic (sinon 409). |
| `affiliate.click.billable-interval` | Duration | `24h` | non nulle, ≥ 0 | Délai minimum entre deux clics facturables d'une même IP sur un même lien. Un clic dans ce délai est redirigé mais non facturé. `0` = tous les clics sont facturables. |
| `affiliate.postback.rate-limit` | int | `5` | > 0 | Nombre maximum de postbacks par annonceur et par fenêtre (sinon 429). |
| `affiliate.postback.window` | Duration | `60s` | non nulle, > 0 | Fenêtre fixe au bout de laquelle le quota de postbacks est rechargé. |
| `affiliate.link.base-url` | String | dev : `http://localhost:8080/r` ; prod : obligatoire | non vide | URL de redirection publique ; le lien d’affiliation est `<base-url>/<code>`. Variable : `AFFILIATE_LINK_BASE_URL`. |
| `affiliate.link.code-length` | int | `12` | > 0, ≤ 32 | Longueur des codes d'affiliation générés (32 = taille de la colonne). |
| `affiliate.jwt.secret` | String | aucun (obligatoire) | ≥ 32 caractères | Clé HMAC de signature des JWT (HS256). Variable : `JWT_SECRET`. |
| `affiliate.jwt.access-token-expiration` | Duration | `15m` | non nulle, > 0 | Durée de vie d'un access token JWT. |
| `affiliate.jwt.refresh-token-expiration` | Duration | `7d` | non nulle, > 0 | Durée de vie d'un refresh token. |
| `affiliate.admin.email` | String | vide | email valide | Email du compte admin créé au démarrage s'il n'en existe aucun. Variable : `ADMIN_EMAIL`. |
| `affiliate.admin.password` | String | vide | — | Mot de passe de cet admin (stocké haché). Vide avec l'email = pas de création. Variable : `ADMIN_PASSWORD`. |

Les records correspondants :

| Préfixe | Record |
|---|---|
| `affiliate.attribution` | `affiliate/config/AttributionProperties` |
| `affiliate.click` | `affiliate/config/ClickProperties` |
| `affiliate.postback` | `affiliate/ratelimit/PostbackRateLimitProperties` |
| `affiliate.link` | `affiliate/config/AffiliateLinkProperties` |
| `affiliate.jwt` | `security/config/JwtProperties` |
| `affiliate.admin` | `profile/config/AdminProperties` |

`spring-boot-configuration-processor` génère `META-INF/spring-configuration-metadata.json` à la compilation :
l'IDE propose l'autocomplétion, le type, la valeur par défaut et la description de ces propriétés dans `application.yaml`.
