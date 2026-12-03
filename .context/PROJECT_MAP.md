# Project: MykyntusRoad
_llm_extractor v3.0 · 2026-12-03 14:33 · 24 files · ~14,803 tokens_

> **How to read:** comments and import/using/package lines are stripped; files marked `[sig]` show signatures only: `{ … }` / `...` = body omitted; `[omitted]` = exists in the project but left out (token budget); `***` = redacted secret.

## Overview
**Stack:** Next.js 16, React 19, Tailwind, TypeScript
**Files:** tsx 145, java 142, ts 42, css 13, md 4, yaml 4, dockerfile 2, json 2, bash 1, xml 1, html 1, js 1
**Manifests:**
- `frontend/package.json` — scripts: dev=`next dev -p 3955` | build=`next build` | start=`next start -p 3955` | lint=`eslint` · deps: lucide-react@1.76.0, motion@14.14.0, next@16.4.6, react@19.3.0, react-dom@19.3.0 · devDeps: @tailwindcss/turbopack, @types/node, @types/react, @types/react-dom, eslint, eslint-config-next, tailwindcss, typescript

### API endpoints
- **AppFieldController**: GET /api/fields (findAll) · POST /api/fields (create) · PUT /api/fields/{id} (update) · DELETE /api/fields/{id} (delete) · POST /api/fields/{fieldId}/options (addOption) · PUT /api/fields/{fieldId}/options/{optionId} (updateOption) · DELETE /api/fields/{fieldId}/options/{optionId} (deleteOption)
- **AuthController**: POST /api/auth/login (login) · GET /api/auth/me (me)
- **DashboardController**: GET /api/dashboard/days (days) · GET /api/batches (batches) · GET /api/batches/{id}/rollback (preview) · POST /api/batches/{id}/rollback (rollback) · GET /api/batches/{id}/restore (restorePreview) · POST /api/batches/{id}/restore (restore) · GET /api/me/work (work)
- **DossierController**: GET /api/dossiers (table) · POST /api/dossiers/search (search) · POST /api/dossiers/external-ids (externalIds) · POST /api/dossiers/facets (facets) · POST /api/dossiers/stats (stats) · PUT /api/dossiers/{dossierId}/values/{fieldId} (updateValue) · PUT /api/dossiers/{dossierId}/flags (setFlags) · DELETE /api/dossiers/{dossierId}/flags (resetFlags) · POST /api/dossiers/export (export) · GET /api/dossiers/{dossierId}/workers/{team} (workers) · POST /api/dossiers/{dossierId}/workers/{team} (join) · DELETE /api/dossiers/{dossierId}/workers/{team} (leave) · GET /api/dossiers/{dossierId}/timeline (timeline)
- **FlagController**: GET /api/flags (list) · POST /api/flags (create) · POST /api/flags/recompute (recompute)
- **ImportController**: POST /api/imports (importFile) · GET /api/imports (history)
- **PreferenceController**: GET /api/me/preferences/{key} (get) · PUT /api/me/preferences/{key} (save)
- **SecTeamController**: GET /api/sec/pilotes (pilotes) · POST /api/sec/pilotes (createPilote) · PUT /api/sec/pilotes/{id} (updatePilote) · DELETE /api/sec/pilotes/{id} (deletePilote) · POST /api/sec/dispatch/summary (summary) · POST /api/sec/dispatch (dispatch) · POST /api/sec/dispatch/assign (assign) · POST /api/sec/dispatch/transfer (transfer) · POST /api/sec/dispatch/unassign (unassign)
- **SecurisationController**: GET /api/sec/sources (sources) · POST /api/sec/imports/{slot} (importFile) · GET /api/sec/imports (history)
- **SourceColumnController**: GET /api/source-columns (findAll) · PUT /api/source-columns/{id} (update)
- **TeamController**: GET /api/teams/{team}/pilotes (pilotes) · POST /api/teams/{team}/dispatch/summary (summary) · POST /api/teams/{team}/dispatch (dispatch) · POST /api/teams/{team}/dispatch/assign (assign) · POST /api/teams/{team}/dispatch/transfer (transfer) · POST /api/teams/{team}/dispatch/unassign (unassign)
- **UserController**: GET /api/users (findAll) · POST /api/users (create) · PUT /api/users/{id} (update) · DELETE /api/users/{id} (delete)

### Front routes
- pages: `/` · `/ChampsPage/ChampsPage` · `/DashboardView/DashboardView` · `/DashboardView/DayRibbon` · `/DonneesPage/DonneesPage` · `/FilesView/FilesView` · `/ImportPage/ImportPage` · `/LoginPage/LoginPage` · `/PilotePage/PilotePage` · `/SecColumnsPage/SecColumnsPage` · `/SecDispatchPage/SecDispatchPage` · `/SecDispatchPage/SecDispatchRoute` · `/SecImportsPage/SecImportsPage` · `/SecPilotesPage/SecPilotesPage` · `/SecWorkspacePage/SecWorkspacePage` · `/SuiviPage/SuiviPage` · `/SuiviView/SuiviView` · `/UtilisateursPage/UtilisateursPage` · `/admin` · `/admin/champs` · `/admin/dashboard` · `/admin/dispatch` · `/admin/donnees` · `/admin/fichiers` · `/admin/import` · `/admin/planification` · `/admin/suivi` · `/admin/utilisateurs` · `/login` · `/pilote` · `/securisation` · `/securisation/colonnes` · `/securisation/dispatch` · `/securisation/espace` · `/securisation/imports` · `/securisation/pilotes`

### Data models
AppField, AppUser, DossierEvent, DossierFieldValue, FieldOption, FlagDefinition, ImportBatch, ImportRow, SourceColumn, UserPreference

## Structure
```
MykyntusRoad/
  .github/workflows/ (1 files omitted)
  backend/
    src/
      main/
        java/com/mykyntus/
          config/ (8 files omitted)
          controller/
            AppFieldController.java [sig]
            AuthController.java [sig]
            DashboardController.java [sig]
            DossierController.java [sig]
            FlagController.java [sig]
            ImportController.java
            PreferenceController.java [sig]
            SecTeamController.java [sig]
            SecurisationController.java
            SourceColumnController.java [sig]
            TeamController.java [sig]
            UserController.java [sig]
          dto/ (47 files omitted)
          entity/ (18 files omitted)
          exception/
            GlobalExceptionHandler.java [sig]
            ApiException.java [omitted]
          mapper/ (1 files omitted)
          repository/ (15 files omitted)
          security/ (3 files omitted)
          service/ (23 files omitted)
          util/ (1 files omitted)
          MykyntusApplication.java
        resources/ (1 files omitted)
      test/ (12 files omitted)
    Dockerfile [omitted]
    pom.xml [omitted]
  docs/description-fonctionnelle/ (1 files omitted)
  frontend/
    src/
      admin/ (15 files omitted)
      app/
        admin/ (11 files omitted)
        login/ (1 files omitted)
        pilote/ (2 files omitted)
        securisation/ (7 files omitted)
        layout.tsx [sig]
        page.tsx [sig]
        globals.css [omitted]
      login/ (2 files omitted)
      pilote/ (2 files omitted)
      securisation/ (16 files omitted)
      shared/
        components/ (95 files omitted)
        context/ (2 files omitted)
        fx/ (2 files omitted)
        hooks/ (11 files omitted)
        pages/ (7 files omitted)
        services/
          importService.ts [sig]
          preferenceService.ts
          secService.ts
          teamService.ts
          userService.ts
          … +6 files omitted
        types/
          index.ts
          navigation.ts [omitted]
        utils/ (10 files omitted)
    README.md
    … +6 files omitted
  README.md
  .env.example [omitted]
  AGENTS.md [omitted]
  docker-compose.yml [omitted]
```

## Files

### README.md
````md
# KynPilote

Import de fichiers Excel (colonnes dynamiques) + suivi des dossiers J-1 / J / J+1.

- **backend/** : Spring Boot 4.1 (Java 21), PostgreSQL, JWT
- **frontend/** : Next.js 16 (App Router, TypeScript, Tailwind v4)

## Démarrage

### 1. Base PostgreSQL

```sql
CREATE DATABASE mykyntus;
```

Les tables sont créées automatiquement au démarrage (`ddl-auto: update`).

### 2. Backend (port 8334)

```powershell
cd backend
$env:DB_PASSWORD = "***"
.\mvnw.cmd spring-boot:run
```

Variables disponibles : `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT`, `APP_JWT_SECRET`, `APP_CORS_ORIGINS`.

### 3. Frontend (port 3955)

```powershell
cd frontend
npm install
npm run dev
```

URL de l'API : `frontend/.env.local` (`NEXT_PUBLIC_API_URL=http://localhost:8334`).

## Déploiement Docker (serveur 10.10.10.25)

```bash
git clone <repo> mykyntus-suivi && cd mykyntus-suivi
cp .env.example .env        # optionnel : changer DB_PASSWORD et APP_JWT_SECRET
docker compose up -d --build   # ou docker-compose up -d --build (ancienne version 1.x)
```

| Service | Conteneur | Port serveur |
|---|---|---|
| PostgreSQL 17 (base `mykyntus_suivi`, créée automatiquement) | `mykyntus-suivi-db` | aucun (réseau Docker interne) |
| Backend Spring Boot | `mykyntus-suivi-backend` | 8334 |
| Frontend Next.js | `mykyntus-suivi-frontend` | 3955 → http://10.10.10.25:3955 |

La base, le schéma `mykyntus_suivi`, les tables et les comptes par défaut sont créés au démarrage : rien à préparer sur le serveur.
Pour utiliser un PostgreSQL existant (ex. `10.10.10.50`, base `pilotdb`), renseigner `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD` dans `.env`.
Tout est préfixé `mykyntus-suivi` (projet, conteneurs, réseau, volume) pour ne pas toucher à l'autre MyKyntus.
`PUBLIC_API_URL` est intégré au frontend au moment du build : après l'avoir changé, relancer `docker compose up -d --build`.
Le build du frontend télécharge les polices Google : le serveur doit avoir accès à Internet pendant le build.

En local, le mot de passe de la base est lu dans `backend/.env` (`DB_PASSWORD=...`, jamais commité).

## Comptes créés au premier démarrage (à changer !)

| Identifiant   | Mot de passe | Rôle                                        |
|---------------|--------------|---------------------------------------------|
| `admin`       | `admin123`   | ADMIN : import principal, colonnes J-1 / J / J+1, utilisateurs (état final sécurisation en lecture) |
| `admin.secu`  | `secu1234`   | ADMIN_SECURISATION : fichiers sécurisation, colonnes, dispatch des pilotes sécurisation |
| `pilote.secu` | `pilote123`  | PILOTE_SECURISATION : section Sécurisation (jusqu'à « Etat final ») |
| `pilote.j`    | `pilote123`  | PILOTE_J : sections J-1 (Cellule plani…), J et J+1, prend ses dossiers lui-même |

Le rôle « Agent planification » n'existe plus : ses comptes deviennent des PILOTE_J au démarrage.

Comptes de l'équipe : `backend/src/main/resources/seed/accounts.csv` (identifiant;nom;rôle;hash BCrypt;compte remplacé),
créés au démarrage s'ils n'existent pas. Un compte existant n'est jamais écrasé (sauf s'il a encore un ancien mot de
passe par défaut public). Les identifiants / mots de passe en clair sont dans `comptes/` (ignoré par git, à ne jamais commiter).

## Fonctionnement

- **Import** : n'importe quel `.xlsx/.xls`. Seule la colonne `Ordre de travail: ID Externe` est obligatoire
  (1 ligne = 1 dossier). Toute nouvelle colonne est enregistrée et affichée automatiquement.
- **Ré-import** : un dossier existant est mis à jour ; les valeurs saisies dans l'application sont conservées.
- **Date du dossier** : colonne `Date`, sinon `Début de la fenêtre d'arrivée`, sinon `Début planifié`,
  ou date forcée lors de l'import.
- **Colonnes de l'application** (Feuil2) : créées par défaut, chaque colonne est une liste déroulante
  dont l'admin gère les valeurs dans « Colonnes & valeurs » (peut aussi passer une colonne en texte libre).
- **Filtres par colonne** (côté serveur) : sur chaque colonne, liste des valeurs avec leur nombre,
  « (Vides) », recherche, filtre « contient », tri croissant / décroissant. Les filtres actifs
  s'affichent en puces au-dessus du tableau. Ordre, colonnes masquées et densité mémorisés par compte.

### Sécurisation

- L'admin sécurisation importe **3 fichiers** (`/securisation/imports`). Chaque ligne est rattachée à son dossier
  par l'identifiant (`Ordre de travail: ID Externe`, `EPS`… ou une colonne dont les valeurs ressemblent à `EPS-0022050200`).
  Les colonnes de chaque fichier sont stockées à part (`S1::`, `S2::`, `S3::`) et il choisit celles qui sont affichées.
- Colonnes de travail des pilotes : **Date de traitement** (= date d'import du fichier, automatique, non modifiable),
  Commentaire de traitement, **Etat final**. La sécurisation s'arrête là : rien de J-1.
- Une colonne « Visible dans le suivi » (ex : Etat final) apparaît en lecture seule pour l'admin et les pilotes J.
- **Alerte J-1** : la veille du rendez-vous (et le jour même), un dossier dont l'« Etat final » est vide est déclaré
  « pas encore sécurisé » : bouclier sur l'EPS, bandeau avec le nombre et un filtre en un clic (`secu=J_MINUS_1,J`).
- Le dispatch sécurisation reste (admin sécurisation) ; un pilote peut aussi rejoindre le dossier d'un collègue.

### J-1 (Cellule plani)

- Chaque dossier injecté arrive avec **Cellule plani = « Planifié »** : tout est visible par tout le monde dès l'import.
- Les colonnes J-1 conditionnelles (Commentaire, Mail / Teams, Mail et leurs « Objet ») n'apparaissent que lorsqu'au
  moins un dossier passe à **« Ouvert »**, et ne sont saisissables que sur ces dossiers. Saisie : admin et pilotes J.
- Dans « Colonnes & valeurs » (admin, onglet J-1), l'interrupteur « Seulement si Cellule plani « Ouvert » » rend une
  colonne conditionnelle.

### Colonne « Pilote » (prendre / rejoindre)

- Plus de dispatch côté admin : un pilote clique sur « Prendre », confirme, et son nom s'affiche. D'autres pilotes
  peuvent **rejoindre** le même dossier : la fenêtre de confirmation montre qui est déjà dessus. On peut aussi le quitter.
- Un pilote ne modifie que les dossiers sur lesquels il travaille ; les autres restent visibles en lecture seule.
- Chaque prise / arrivée / départ et chaque saisie est enregistré dans le **cycle de vie** (section « Intervenants » :
  qui est sur le dossier, ses actions, la dernière).
- API : `GET|POST|DELETE /api/dossiers/{id}/workers/{SECURISATION|J}`.

### Drapeaux et colonnes

- Les drapeaux sont collés à l'ID Externe (même cellule, colonne figée) : ils restent toujours à côté de l'EPS.
- « Colonnes » : chaque profil choisit l'**ordre** (glisser-déposer, flèches, Alt + ↑ ↓) et les colonnes affichées.
  C'est enregistré sur le compte (`/api/me/preferences/grid.<tableau>`), donc identique sur tous les postes.

### Cycle de vie d'un dossier

- Chaque création / modification par un import et chaque saisie (ancienne → nouvelle valeur, auteur, date) est historisée.
- Survoler un ID Externe **3 secondes** : road map (étape atteinte, événements, modifications).
  Cliquer : panneau complet (étapes Import → Sécurisation → J-1 → J → J+1, intervenants, historique).
- `GET /api/dossiers/{id}/timeline`.

### Raccourcis

| Raccourci  | Action                                              |
|------------|-----------------------------------------------------|
| `Ctrl + K` | Palette : aller à une page, chercher un ID Externe |
| `Ctrl + B` | Réduire / agrandir la barre latérale                |
| `/`        | Aller dans la recherche du tableau                  |

### Design system (« 2080 »)

- Classes dans `frontend/src/app/globals.css` (`@layer components`) : `surface` / `surface-pop` (blanc + liseré
  dégradé), `spotlight` (lumière qui suit le curseur), `hud-corners`, `sheen` (reflet des boutons),
  `edge-beam`, `stripes`, `skeleton`, `app-canvas` (fond statique : halos + grille + grain).
- Composants : `Surface` (carte holo, options `spotlight`, `corners`, `interactive`), `RevealText`
  (mots révélés), `ScrambleText` (effet décodage), `ProgressRing`, `LiveDot`.
- Polices : Space Grotesk (titres, chiffres), Inter (texte), JetBrains Mono (libellés, IDs).
- Règles de performance : animations uniquement sur `transform` / `opacity`, aucun `filter: blur`
  ni `backdrop-filter`, halos en `radial-gradient`, repositionnement des popovers limité à 1 par frame,
  seules les 20 premières lignes du tableau sont animées, `prefers-reduced-motion` respecté.

### API du tableau

- `POST /api/dossiers/search` : `{ date, search, filters: [{ key, values, text }], sort: { key, direction }, page, size }`
- `POST /api/dossiers/facets` : `{ criteria, key, q }` → valeurs distinctes + nombre (filtre de la colonne ignoré)
- `POST /api/dossiers/stats` : total et dossiers traités par section
- Clés de colonnes : `date`, `idExterne`, `raw:<nom de colonne du fichier>`, `field:<id>`

## Structure

```
backend/src/main/java/com/mykyntus/
  config/       SecurityConfig, AppProperties, DataSeeder
  controller/   REST (auth, imports, dossiers, fields, source-columns, users)
  dto/          records request/response par domaine
  entity/       JPA (Dossier, AppField, FieldOption, DossierFieldValue, ...)
  exception/    ApiException + GlobalExceptionHandler
  mapper/       entity -> DTO
  repository/   Spring Data (+ repository/search : requêtes dynamiques filtres / facets / tri)
  security/     JWT, UserDetailsService
  service/      logique métier (+ service/excel : lecture des fichiers)
  util/

frontend/src/
  app/          routes uniquement (fichiers minces qui affichent une page)
  admin/        pages/<Page>/<Page>.tsx  +  components/<type>/<Composant>/<Composant>.tsx
  pilote/       pages/PilotePage
  login/        pages/LoginPage
  shared/       composants communs (button/Button1, input/Input1, select/Select1, card/Card1,
                table/DossierTable, ...), services API, contexte auth, types, hooks
```

## Tests

```powershell
cd backend
.\mvnw.cmd test
```

Test d'intégration (H2) : import → saisie → droits par rôle → ré-import.
````

### backend/src/main/java/com/mykyntus/MykyntusApplication.java
```java
@SpringBootApplication
@ConfigurationPropertiesScan
public class MykyntusApplication {

    public static void main(String[] args) {
        SpringApplication.run(MykyntusApplication.class, args);
    }
}
```

### backend/src/main/java/com/mykyntus/controller/AppFieldController.java · signatures only
```java
@RestController
@RequestMapping("/api/fields")
@RequiredArgsConstructor
public class AppFieldController {

    private final AppFieldService fieldService;

    @GetMapping
    public List<AppFieldResponse> findAll() { … }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppFieldResponse create(@Valid @RequestBody AppFieldRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    @PutMapping("/{id}")
    public AppFieldResponse update(@PathVariable Long id, @Valid @RequestBody AppFieldRequest request,
                                   @AuthenticationPrincipal Jwt jwt) { … }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/{fieldId}/options")
    @ResponseStatus(HttpStatus.CREATED)
    public FieldOptionResponse addOption(@PathVariable Long fieldId, @Valid @RequestBody FieldOptionRequest request,
                                         @AuthenticationPrincipal Jwt jwt) { … }

    @PutMapping("/{fieldId}/options/{optionId}")
    public FieldOptionResponse updateOption(@PathVariable Long fieldId, @PathVariable Long optionId,
                                            @Valid @RequestBody FieldOptionRequest request,
                                            @AuthenticationPrincipal Jwt jwt) { … }

    @DeleteMapping("/{fieldId}/options/{optionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOption(@PathVariable Long fieldId, @PathVariable Long optionId, @AuthenticationPrincipal Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/AuthController.java · signatures only
```java
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) { … }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/DashboardController.java · signatures only
```java
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final BatchService batchService;
    private final BatchRestoreService restoreService;

    @GetMapping("/dashboard/days")
    public List<DashboardService.DayStat> days(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) { … }

    @GetMapping("/batches")
    public List<BatchSummaryResponse> batches(@RequestParam(defaultValue = "200") int limit, @AuthenticationPrincipal Jwt jwt) { … }

    @GetMapping("/batches/{id}/rollback")
    public BatchSummaryResponse.Preview preview(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/batches/{id}/rollback")
    public BatchSummaryResponse.Preview rollback(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { … }

    @GetMapping("/batches/{id}/restore")
    public BatchSummaryResponse.RestorePreview restorePreview(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/batches/{id}/restore")
    public BatchSummaryResponse.RestorePreview restore(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { … }

    @GetMapping("/me/work")
    public DashboardService.Work work(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since,
                                      @AuthenticationPrincipal Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/DossierController.java · signatures only
```java
@RestController
@RequestMapping("/api/dossiers")
@RequiredArgsConstructor
public class DossierController {

    private final DossierService dossierService;
    private final DossierValueService valueService;
    private final DossierTimelineService timelineService;
    private final FlagService flagService;
    private final ExportService exportService;
    private final WorkerService workerService;

    @GetMapping
    public DossierTableResponse table(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) { … }

    @PostMapping("/search")
    public DossierTableResponse search(@RequestBody DossierSearchRequest request) { … }

    @PostMapping("/external-ids")
    public List<String> externalIds(@RequestBody DossierSearchRequest request) { … }

    @PostMapping("/facets")
    public FacetResponse facets(@Valid @RequestBody FacetRequest request) { … }

    @PostMapping("/stats")
    public DossierStatsResponse stats(@RequestBody DossierSearchRequest request) { … }

    @PutMapping("/{dossierId}/values/{fieldId}")
    public FieldValueResponse updateValue(@PathVariable Long dossierId,
                                          @PathVariable Long fieldId,
                                          @RequestBody FieldValueUpdateRequest request,
                                          @AuthenticationPrincipal Jwt jwt) { … }

    @PutMapping("/{dossierId}/flags")
    public DossierFlagsResponse setFlags(@PathVariable Long dossierId, @RequestBody DossierFlagsRequest request,
                                         @AuthenticationPrincipal Jwt jwt) { … }

    @DeleteMapping("/{dossierId}/flags")
    public DossierFlagsResponse resetFlags(@PathVariable Long dossierId, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody ExportRequest request) { … }

    @GetMapping("/{dossierId}/workers/{team}")
    public DossierWorkersResponse workers(@PathVariable Long dossierId, @PathVariable String team) { … }

    @PostMapping("/{dossierId}/workers/{team}")
    public DossierWorkersResponse join(@PathVariable Long dossierId, @PathVariable String team, @AuthenticationPrincipal Jwt jwt) { … }

    @DeleteMapping("/{dossierId}/workers/{team}")
    public DossierWorkersResponse leave(@PathVariable Long dossierId, @PathVariable String team, @AuthenticationPrincipal Jwt jwt) { … }

    @GetMapping("/{dossierId}/timeline")
    public DossierTimelineResponse timeline(@PathVariable Long dossierId) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/FlagController.java · signatures only
```java
@RestController
@RequestMapping("/api/flags")
@RequiredArgsConstructor
public class FlagController {

    private final FlagService flagService;
    private final FlagRecomputeService recomputeService;

    @GetMapping
    public List<FlagResponse> list() { … }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlagResponse create(@Valid @RequestBody FlagCreateRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/recompute")
    public Map<String, Integer> recompute(@AuthenticationPrincipal Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/ImportController.java
```java
@RestController
@RequestMapping("/api/imports")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResultResponse importFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal Jwt jwt) {
        return importService.importMain(file, date, jwt.getSubject());
    }

    @GetMapping
    public List<ImportBatchResponse> history() {
        return importService.mainHistory();
    }
}
```

### backend/src/main/java/com/mykyntus/controller/PreferenceController.java · signatures only
```java
@RestController
@RequestMapping("/api/me/preferences")
@RequiredArgsConstructor
public class PreferenceController {

    private final PreferenceService preferenceService;

    @GetMapping("/{key}")
    public PreferenceResponse get(@PathVariable String key, @AuthenticationPrincipal Jwt jwt) { … }

    @PutMapping("/{key}")
    public PreferenceResponse save(@PathVariable String key, @Valid @RequestBody PreferenceRequest request,
                                   @AuthenticationPrincipal Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/SecTeamController.java · signatures only
```java
@RestController
@RequestMapping("/api/sec")
@RequiredArgsConstructor
public class SecTeamController {

    private final PiloteService piloteService;
    private final DispatchService dispatchService;

    @GetMapping("/pilotes")
    public List<PiloteResponse> pilotes() { … }

    @PostMapping("/pilotes")
    @ResponseStatus(HttpStatus.CREATED)
    public PiloteResponse createPilote(@Valid @RequestBody PiloteCreateRequest request) { … }

    @PutMapping("/pilotes/{id}")
    public PiloteResponse updatePilote(@PathVariable Long id, @Valid @RequestBody PiloteUpdateRequest request) { … }

    @DeleteMapping("/pilotes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePilote(@PathVariable Long id) { … }

    @PostMapping("/dispatch/summary")
    public DispatchSummary summary(@RequestBody DossierSearchRequest criteria) { … }

    @PostMapping("/dispatch")
    public DispatchResult dispatch(@RequestBody DispatchRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/dispatch/assign")
    public DispatchResult assign(@RequestBody AssignRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/dispatch/transfer")
    public DispatchResult transfer(@RequestBody TransferRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/dispatch/unassign")
    public DispatchResult unassign(@RequestBody UnassignRequest request, @AuthenticationPrincipal Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/SecurisationController.java
```java
@RestController
@RequestMapping("/api/sec")
@RequiredArgsConstructor
public class SecurisationController {

    private final ImportService importService;

    @GetMapping("/sources")
    public List<SecSourceResponse> sources() {
        return importService.securisationSources();
    }

    @PostMapping(value = "/imports/{slot}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResultResponse importFile(@PathVariable int slot, @RequestParam("file") MultipartFile file,
                                           @RequestParam(value = "date", required = false)
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                           @AuthenticationPrincipal Jwt jwt) {
        return importService.importSecurisation(slot, file, date, jwt.getSubject());
    }

    @GetMapping("/imports")
    public List<ImportBatchResponse> history() {
        return importService.securisationHistory();
    }
}
```

### backend/src/main/java/com/mykyntus/controller/SourceColumnController.java · signatures only
```java
@RestController
@RequestMapping("/api/source-columns")
@RequiredArgsConstructor
public class SourceColumnController {

    private final SourceColumnService service;

    @GetMapping
    public List<SourceColumnResponse> findAll(@AuthenticationPrincipal Jwt jwt) { … }

    @PutMapping("/{id}")
    public SourceColumnResponse update(@PathVariable Long id, @RequestBody SourceColumnUpdateRequest request,
                                       @AuthenticationPrincipal Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/TeamController.java · signatures only
```java
@RestController
@RequestMapping("/api/teams/{team}")
@RequiredArgsConstructor
public class TeamController {

    private final PiloteService piloteService;
    private final DispatchService dispatchService;

    @GetMapping("/pilotes")
    public List<PiloteResponse> pilotes(@PathVariable String team) { … }

    @PostMapping("/dispatch/summary")
    public DispatchSummary summary(@PathVariable String team, @RequestBody DossierSearchRequest criteria, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/dispatch")
    public DispatchResult dispatch(@PathVariable String team, @RequestBody DispatchRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/dispatch/assign")
    public DispatchResult assign(@PathVariable String team, @RequestBody AssignRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/dispatch/transfer")
    public DispatchResult transfer(@PathVariable String team, @RequestBody TransferRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    @PostMapping("/dispatch/unassign")
    public DispatchResult unassign(@PathVariable String team, @RequestBody UnassignRequest request, @AuthenticationPrincipal Jwt jwt) { … }

    private static Team managed(String value, Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/controller/UserController.java · signatures only
```java
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<UserResponse> findAll() { … }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserCreateRequest request) { … }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request,
                               @AuthenticationPrincipal Jwt jwt) { … }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) { … }
}
```

### backend/src/main/java/com/mykyntus/exception/GlobalExceptionHandler.java · signatures only
```java
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex) { … }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) { … }

    @ExceptionHandler({BadCredentialsException.class, DisabledException.class})
    public ResponseEntity<ErrorResponse> handleBadCredentials(RuntimeException ex) { … }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) { … }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) { … }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleUploadSize(MaxUploadSizeExceededException ex) { … }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception ex) { … }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message) { … }
}
```

### frontend/README.md
````md
This is a [Next.js](https://nextjs.org) project bootstrapped with [`create-next-app`](https://nextjs.org/docs/app/api-reference/cli/create-next-app).

## Getting Started

First, run the development server:

```bash
npm run dev
# or
yarn dev
# or
pnpm dev
# or
bun dev
```

Open [http://localhost:3000](http://localhost:3000) with your browser to see the result.

You can start editing the page by modifying `app/page.tsx`. The page auto-updates as you edit the file.

This project uses [`next/font`](https://nextjs.org/docs/app/building-your-application/optimizing/fonts) to automatically optimize and load [Geist](https://vercel.com/font), a new font family for Vercel.

## Learn More

To learn more about Next.js, take a look at the following resources:

- [Next.js Documentation](https://nextjs.org/docs) - learn about Next.js features and API.
- [Learn Next.js](https://nextjs.org/learn) - an interactive Next.js tutorial.

You can check out [the Next.js GitHub repository](https://github.com/vercel/next.js) - your feedback and contributions are welcome!

## Deploy on Vercel

The easiest way to deploy your Next.js app is to use the [Vercel Platform](https://vercel.com/new?utm_medium=default-template&filter=next.js&utm_source=create-next-app&utm_campaign=create-next-app-readme) from the creators of Next.js.

Check out our [Next.js deployment documentation](https://nextjs.org/docs/app/building-your-application/deploying) for more details.
````

### frontend/src/app/layout.tsx · signatures only
```tsx
import type { Metadata } from "next";
import { Inter, JetBrains_Mono, Space_Grotesk } from "next/font/google";
import { AppProviders } from "@/shared/components/providers/AppProviders/AppProviders";
import "./globals.css";

const inter = Inter({ variable: "--font-inter", subsets: ["latin"], display: "swap" });
const display = Space_Grotesk({ variable: "--font-space", subsets: ["latin"], display: "swap" });
const mono = JetBrains_Mono({ variable: "--font-jetbrains", subsets: ["latin"], display: "swap" });

export const metadata: Metadata = {
  title: "KynPilote",
  description: "Suivi des dossiers - import et pilotage J-1 / J / J+1",
};

export default function RootLayout({ children }: LayoutProps<"/">) { … }
```

### frontend/src/app/page.tsx · signatures only
```tsx
"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { BrandLoader } from "@/shared/components/layout/BrandLoader/BrandLoader";
import { homeFor, useAuth } from "@/shared/context/AuthContext";

export default function Home() { … }
```

### frontend/src/shared/services/importService.ts · signatures only
```ts
import { api } from "./api";
import type { ImportBatch, ImportResult, SourceColumn } from "../types";

export const importService = {
  upload: (file: File, date?: string, onProgress?: (ratio: number) => void) => { … },
  history: () => api.get<ImportBatch[]>("/api/imports"),
  sourceColumns: () => api.get<SourceColumn[]>("/api/source-columns"),
  setColumnVisible: (id: number, visible: boolean) => api.put<SourceColumn>(`/api/source-columns/${id}`, { visible }),
};
```

### frontend/src/shared/services/preferenceService.ts
```ts
import { api } from "./api";

export interface Preference {
  key: string;
  value: string | null;
  updatedAt: string | null;
}

export const preferenceService = {
  get: (key: string) => api.get<Preference>(`/api/me/preferences/${encodeURIComponent(key)}`),
  save: (key: string, value: string | null) => api.put<Preference>(`/api/me/preferences/${encodeURIComponent(key)}`, { value }),
};
```

### frontend/src/shared/services/secService.ts
```ts
import { api } from "./api";
import { toBody } from "./dossierService";
import type { DispatchResult, DispatchSummary, DossierCriteria, ImportBatch, ImportResult, Pilote, SecSource } from "../types";

export interface PilotePayload {
  username?: string;
  password?: string;
  fullName?: string;
  active?: boolean;
}

export const secService = {
  sources: () => api.get<SecSource[]>("/api/sec/sources"),
  history: () => api.get<ImportBatch[]>("/api/sec/imports"),
  upload: (slot: number, file: File, onProgress?: (ratio: number) => void, date?: string) => {
    const form = new FormData();
    form.append("file", file);
    return api.upload<ImportResult>(`/api/sec/imports/${slot}`, form, { onProgress, query: { date } });
  },

  pilotes: () => api.get<Pilote[]>("/api/sec/pilotes"),
  createPilote: (p: { username: string; password: string; fullName?: string }) => api.post<Pilote>("/api/sec/pilotes", p),
  updatePilote: (id: number, p: { fullName?: string | null; active: boolean; password?: string }) =>
    api.put<Pilote>(`/api/sec/pilotes/${id}`, p),
  deletePilote: (id: number) => api.delete(`/api/sec/pilotes/${id}`),

  summary: (criteria: DossierCriteria) => api.post<DispatchSummary>("/api/sec/dispatch/summary", toBody(criteria)),
  dispatch: (criteria: DossierCriteria, pilotes: string[], onlyUnassigned: boolean) =>
    api.post<DispatchResult>("/api/sec/dispatch", { criteria: toBody(criteria), pilotes, onlyUnassigned }),
  assign: (dossierIds: number[], pilote: string | null) => api.post<DispatchResult>("/api/sec/dispatch/assign", { dossierIds, pilote }),
  transfer: (criteria: DossierCriteria, from: string, to: string[], count: number | null, includeTreated = false) =>
    api.post<DispatchResult>("/api/sec/dispatch/transfer", { criteria: toBody(criteria), from, to, count, includeTreated }),
  unassign: (criteria: DossierCriteria, pilote: string | null, includeTreated = false) =>
    api.post<DispatchResult>("/api/sec/dispatch/unassign", { criteria: toBody(criteria), pilote, includeTreated }),
};
```

### frontend/src/shared/services/teamService.ts
```ts
import { api } from "./api";
import { toBody } from "./dossierService";
import type { DispatchResult, DispatchSummary, DossierCriteria, Pilote, Team } from "../types";

export const teamService = {
  pilotes: (team: Team) => api.get<Pilote[]>(`/api/teams/${team}/pilotes`),
  summary: (team: Team, criteria: DossierCriteria) => api.post<DispatchSummary>(`/api/teams/${team}/dispatch/summary`, toBody(criteria)),
  dispatch: (team: Team, criteria: DossierCriteria, pilotes: string[], onlyUnassigned: boolean) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch`, { criteria: toBody(criteria), pilotes, onlyUnassigned }),
  assign: (team: Team, dossierIds: number[], pilote: string | null) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch/assign`, { dossierIds, pilote }),
  transfer: (team: Team, criteria: DossierCriteria, from: string, to: string[], count: number | null, includeTreated = false) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch/transfer`, { criteria: toBody(criteria), from, to, count, includeTreated }),
  unassign: (team: Team, criteria: DossierCriteria, pilote: string | null, includeTreated = false) =>
    api.post<DispatchResult>(`/api/teams/${team}/dispatch/unassign`, { criteria: toBody(criteria), pilote, includeTreated }),
};
```

### frontend/src/shared/services/userService.ts
```ts
import { api } from "./api";
import type { Role, User } from "../types";

export interface UserCreatePayload {
  username: string;
  password: string;
  fullName?: string;
  role: Role;
}

export interface UserUpdatePayload {
  fullName?: string;
  role: Role;
  active: boolean;
  password?: string;
}

export const userService = {
  list: () => api.get<User[]>("/api/users"),
  create: (payload: UserCreatePayload) => api.post<User>("/api/users", payload),
  update: (id: number, payload: UserUpdatePayload) => api.put<User>(`/api/users/${id}`, payload),
  remove: (id: number) => api.delete(`/api/users/${id}`),
};
```

### frontend/src/shared/types/index.ts
```ts
export type Role = "ADMIN" | "ADMIN_SECURISATION" | "PILOTE_SECURISATION" | "PILOTE_J";
export type FieldSection = "SECURISATION" | "J_MINUS_1" | "PLANIFICATION" | "J" | "J_PLUS_1";
export type Team = "SECURISATION" | "J";
export type Delay = "DONE" | "ON_TIME" | "SOON" | "LATE" | "CANCELLED";
export type FieldType = "SELECT" | "TEXT" | "DATE" | "USER";
export type DataSource = "MAIN" | "SEC_GLOBAL" | "SEC_1" | "SEC_2" | "SEC_3";

export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: "Administrateur",
  ADMIN_SECURISATION: "Admin sécurisation",
  PILOTE_SECURISATION: "Pilote sécurisation",
  PILOTE_J: "Pilote",
};

export const TEAM_LABELS: Record<Team, string> = {
  SECURISATION: "Pilote sécurisation",
  J: "Pilote",
};

export function teamOf(role: Role | undefined): Team | null {
  if (role === "PILOTE_SECURISATION") return "SECURISATION";
  if (role === "PILOTE_J") return "J";
  return null;
}

export function joinableTeam(role: Role | undefined): Team | null {
  return role === "ADMIN" ? "J" : teamOf(role);
}

export function assigneeKey(team: Team): string {
  return team === "SECURISATION" ? "assignee" : `assignee:${team}`;
}

export const DELAY_LABELS: Record<Delay, string> = {
  LATE: "En retard",
  SOON: "Bientôt en retard",
  ON_TIME: "Dans les délais",
  DONE: "Clôturé",
  CANCELLED: "Annulé",
};

export const SECTION_LABELS: Record<FieldSection, string> = {
  SECURISATION: "Sécurisation",
  J_MINUS_1: "J-1",
  PLANIFICATION: "Planification",
  J: "J",
  J_PLUS_1: "J+1 à 12h00",
};

export const SECTIONS: FieldSection[] = ["SECURISATION", "J_MINUS_1", "J", "J_PLUS_1"];
export const MAIN_SECTIONS: FieldSection[] = ["J_MINUS_1", "J", "J_PLUS_1"];
export const SECURISATION_SECTIONS: FieldSection[] = ["SECURISATION"];
export const ADMIN_FIELD_SECTIONS: FieldSection[] = ["J_MINUS_1", "J", "J_PLUS_1"];
export const SEC_FIELD_SECTIONS: FieldSection[] = ["SECURISATION"];

export function fieldInTab(field: { section: FieldSection }, tab: FieldSection): boolean {
  return field.section === tab;
}

export const CELLULE_PLANI = "j1_cellule_plani";

export const SEC_SOURCES: DataSource[] = ["SEC_GLOBAL", "SEC_1", "SEC_2", "SEC_3"];
export const SOURCE_LABELS: Record<DataSource, string> = {
  MAIN: "Fichier principal",
  SEC_GLOBAL: "Fichier global",
  SEC_1: "Fichier sécurisation 1",
  SEC_2: "Fichier sécurisation 2",
  SEC_3: "Fichier sécurisation 3",
};

export interface User {
  id: number;
  username: string;
  fullName: string | null;
  role: Role;
  active: boolean;
  editableSections: FieldSection[];
}

export interface LoginResponse {
  token: string;
  user: User;
}

export interface FieldOption {
  id: number;
  value: string;
  position: number;
  active: boolean;
}

export interface AppField {
  id: number;
  code: string;
  label: string;
  section: FieldSection;
  sectionLabel: string;
  type: FieldType;
  position: number;
  active: boolean;
  published: boolean;
  planification: boolean;
  auto: boolean;
  options: FieldOption[];
}

export interface SourceColumn {
  id: number;
  name: string;
  label: string;
  source: DataSource;
  position: number;
  visible: boolean;
}

export interface DossierRow {
  id: number;
  idExterne: string;
  date: string;
  raw: Record<string, string>;
  values: Record<string, string>;
  flags: string[];
  flagsManual: boolean;
  assignedTo: string | null;
  assignedJ: string | null;
  workers: Partial<Record<Team, string[]>>;
  planification: boolean;
  horsSecu: boolean;
  delay: Delay;
  secuAlert: SecuAlert | null;
}

export type SecuAlert = "J_MINUS_1" | "J";
export const SECU_ALERT_LABELS: Record<SecuAlert, string> = {
  J_MINUS_1: "À sécuriser · RDV demain",
  J: "Non sécurisé · RDV aujourd'hui",
};

export function assigneeOf(row: DossierRow, team: Team): string | null {
  return team === "SECURISATION" ? row.assignedTo : row.assignedJ;
}

export function workersOf(row: DossierRow, team: Team): string[] {
  const lead = assigneeOf(row, team);
  const others = (row.workers?.[team] ?? []).filter((u) => u !== lead);
  return lead ? [lead, ...others] : others;
}

export interface DossierWorkers {
  dossierId: number;
  team: Team;
  lead: string | null;
  workers: { team: Team; username: string; name: string; lead: boolean; joinedAt: string | null }[];
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface DossierTable {
  sourceColumns: SourceColumn[];
  fields: AppField[];
  rows: Page<DossierRow>;
  openCount: number;
  names: Record<string, string>;
}

export type FilterOp = "contains" | "notContains" | "equals" | "notEquals" | "startsWith" | "endsWith" | "empty" | "notEmpty" | "between";

export interface ColumnFilter {
  key: string;
  values?: string[] | null;
  text?: string | null;
  op?: FilterOp | null;
  from?: string | null;
  to?: string | null;
}

export type ProgressStatus = "UNTOUCHED" | "IN_PROGRESS" | "DONE";
export const PROGRESS_LABELS: Record<ProgressStatus, string> = {
  UNTOUCHED: "Non touchés",
  IN_PROGRESS: "En cours",
  DONE: "Traités",
};

export interface SortSpec {
  key: string;
  direction: "asc" | "desc";
}

export interface DossierCriteria {
  pin?: { team: Team; username: string } | null;
  date: string;
  search: string;
  filters: ColumnFilter[];
  sort: SortSpec | null;
  page: number;
  size: number;
}

export interface FacetValue {
  value: string;
  count: number;
}

export interface FacetResponse {
  key: string;
  values: FacetValue[];
  emptyCount: number;
  truncated: boolean;
}

export interface SectionStat {
  section: FieldSection;
  label: string;
  treated: number;
  fields: number;
  done: number;
}

export interface DossierStats {
  total: number;
  sections: SectionStat[];
  secuPending: number;
}

export interface FieldValue {
  dossierId: number;
  fieldId: number;
  value: string | null;
  updatedBy: string | null;
  updatedAt: string | null;
  autoFilled: Record<string, string>;
  open: boolean;
}

export interface ImportResult {
  batchId: number;
  fileName: string;
  totalRows: number;
  createdRows: number;
  updatedRows: number;
  skippedRows: number;
  columns: string[];
  newColumns: string[];
  warnings: string[];
}

export interface ImportBatch {
  id: number;
  fileName: string;
  source: DataSource;
  importedBy: string;
  importedAt: string;
  totalRows: number;
  createdRows: number;
  updatedRows: number;
  skippedRows: number;
}

export interface SecSource {
  slot: number;
  source: DataSource;
  lastImport: ImportBatch | null;
  columns: number;
  visible: number;
}

export type EventType =
  | "CREATED"
  | "IMPORT_UPDATED"
  | "DATA_RECEIVED"
  | "VALUE_SET"
  | "VALUE_CLEARED"
  | "FLAGS_CHANGED"
  | "ASSIGNED"
  | "IMPORT_CANCELLED"
  | "IMPORT_RESTORED"
  | "JOINED"
  | "LEFT";
export type StageStatus = "DONE" | "CURRENT" | "PENDING";

export interface StageField {
  id: number;
  label: string;
  type: FieldType;
  value: string | null;
  required: boolean;
  by: string | null;
  at: string | null;
}

export interface TimelineStage {
  key: string;
  label: string;
  status: StageStatus;
  at: string | null;
  detail: string | null;
  fields: StageField[];
}

export interface TimelineMail {
  fieldId: number;
  label: string;
  section: FieldSection;
  sectionLabel: string;
  value: string | null;
  objet: string | null;
  by: string | null;
  at: string | null;
}

export interface TimelineEvent {
  id: number;
  type: EventType;
  section: FieldSection | null;
  sectionLabel: string | null;
  field: string | null;
  oldValue: string | null;
  newValue: string | null;
  detail: string | null;
  actor: string | null;
  at: string;
}

export interface DossierTimeline {
  id: number;
  idExterne: string;
  date: string;
  createdAt: string;
  updatedAt: string | null;
  stages: TimelineStage[];
  edits: number;
  events: TimelineEvent[];
  mails: TimelineMail[];
  delay: Delay;
  planification: boolean;
  horsSecu: boolean;
  assignees: { team: Team; label: string; name: string }[];
  contributors: Contributor[];
  secuAlert: SecuAlert | null;
  versions: DossierVersion[];
}

export interface DossierVersion {
  id: number;
  date: string;
  delay: Delay;
  current: boolean;
}

export interface Contributor {
  username: string;
  name: string;
  team: Team | null;
  teamLabel: string | null;
  lead: boolean;
  active: boolean;
  joinedAt: string | null;
  actions: number;
  lastAt: string | null;
  lastAction: string | null;
}

export type FlagColor =
  | "RED" | "ORANGE" | "VIOLET" | "AMBER" | "BLUE" | "TURQUOISE" | "EMERALD" | "CYAN" | "PINK" | "INDIGO" | "LIME"
  | "VIOLET_VIF" | "FUCHSIA" | "BLEU_CIEL" | "ARDOISE" | "PIERRE";

export const CUSTOM_FLAG_COLORS: { value: FlagColor; label: string }[] = [
  { value: "VIOLET_VIF", label: "Violet vif" },
  { value: "FUCHSIA", label: "Fuchsia" },
  { value: "BLEU_CIEL", label: "Bleu ciel" },
  { value: "ARDOISE", label: "Ardoise" },
  { value: "PIERRE", label: "Pierre" },
];

export interface Flag {
  id: number;
  code: string;
  label: string;
  color: FlagColor;
  builtin: boolean;
  position: number;
}

export interface DossierFlags {
  dossierId: number;
  flags: string[];
  manual: boolean;
}

export interface Pilote {
  id: number;
  username: string;
  fullName: string | null;
  active: boolean;
  createdAt: string;
  assigned: number;
  treated: number;
}

export interface PiloteLoad {
  username: string;
  fullName: string | null;
  active: boolean;
  assigned: number;
  treated: number;
  flags: Record<string, number>;
}

export interface DispatchSummary {
  total: number;
  treated: number;
  unassigned: number;
  unassignedFlags: Record<string, number>;
  pilotes: PiloteLoad[];
}

export interface DispatchResult {
  moved: number;
  summary: DispatchSummary | null;
  followed: number;
}

export type DayStatus = "LATE" | "SOON" | "ON_TIME" | "DONE" | "CANCELLED" | "EMPTY";

export interface DayStat {
  date: string;
  total: number;
  done: number;
  late: number;
  soon: number;
  onTime: number;
  horsSecu: number;
  planification: number;
  unassignedSecu: number;
  unassignedJ: number;
  unsecured: number;
  cancelled: number;
  status: DayStatus;
}

export interface BatchSummary {
  id: number;
  fileName: string;
  source: DataSource;
  importedBy: string;
  importedAt: string;
  totalRows: number;
  createdRows: number;
  updatedRows: number;
  skippedRows: number;
  rolledBack: boolean;
  rolledBackAt: string | null;
  rolledBackBy: string | null;
  canRollback: boolean;
  canRestore: boolean;
  dossiers: number;
  done: number;
  late: number;
  soon: number;
  onTime: number;
  unassigned: number;
  cancelled: number;
  firstDate: string | null;
  lastDate: string | null;
}

export interface RestorePreview {
  id: number;
  fileName: string;
  dossiers: number;
  revived: number;
  pilots: number;
  worked: number;
  columns: number;
  missing: number;
}

export interface RollbackPreview {
  id: number;
  fileName: string;
  cancelled: number;
  restored: number;
  kept: number;
  worked: number;
}

export interface PilotWork {
  team: Team | null;
  open: number;
  fresh: number;
  latest: string | null;
}
```
## Not included
- omitted (budget): 334 files — see `[omitted]` in Structure
