# Image Describer 

Purpose: To describe any image into text, giving you a description of said image. Allowing for some to read or hear, how this is described in text.

## Teammates who contributed
Henry Arevalo, Sheraz Rahim, Patrick Hickey, Michael Hickey, Paul Quigley, and Muhammad Faseeh

## How it fits together

| Folder | What it is |
|---|---|
| `frontend/` | The screens: React and TypeScript, built with Vite |
| `src/` | Spring Boot: accounts, saved descriptions, and the image models |

The browser sends the chosen photo to the Spring Boot app running on the same computer. By default the app
only accepts connections from this computer, so the picture does not leave it.

## Running the application

You need Java 25, Node.js and Docker Desktop (for the PostgreSQL database, see Database below). Commands are for PowerShell, from the project folder.

1. Build the screens (first time, and after changing anything in `frontend/`):

   ```powershell
   cd frontend
   npm install
   npm run build
   cd ..
   ```

2. Start the database (see Database below), then the app. `mvnw` needs `JAVA_HOME`; point it at your Java 25 folder if it is not already set:

   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.5.0.2"
   .\mvnw.cmd spring-boot:run
   ```

3. Open <http://localhost:8080>.

In IntelliJ, run `BackendApplication` after step 1.

While changing the screens, leave the app running and start npm run dev in frontend/, then open http://localhost:5173. Changes appear as you save.


## Tests

```powershell
.\mvnw.cmd test
```

The API tests use their own `apitest` schema in the Docker PostgreSQL database, so start it first
(`docker compose up -d`). The schema is dropped when the tests end; your real tables are not touched.

```powershell
cd frontend; npm test
```

## Image recognition (Florence-2)

Pictures are described by Microsoft's Florence-2-base model (MIT licence), run locally through ONNX Runtime.
It also reads text printed in the picture. No account or key is needed.

- The first picture downloads about 275 MB of model files into `~/.image-describer/models/florence-2-base/`
  and checks each one against a SHA-256 hash. The status line shows progress. On a slow connection the browser
  may give up first; wait for the download to finish, then choose the picture again.
- If Florence-2 cannot run (offline, low memory), the app falls back to a colour description and the small
  MobileNetV2 classifier (about 3.7 MB), so a description always appears.
- `FlorenceGeneratorIntegrationTest` runs the real model and skips itself when the files are not downloaded.

A description can be wrong, whichever model wrote it.

## Note (A quicker set up)
If you have any AI in installed in your complier, it can do these steps for you!
Then the only thing you would need to do! Is to run the application and then open http://localhost:8080 or http://localhost:5173

Check to see if either localhost works, one of them should display the application. 

## Settings (environment variables)

| Name | Effect |
|---|---|
| `FLORENCE_ENABLED=false` | Skip Florence-2 and use only the small model |
| `SERVER_ADDRESS=0.0.0.0` | Let other computers connect. Their photos are then sent over the network |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Use a different PostgreSQL server (below) |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `APP_MAIL_FROM`, `APP_BASE_URL` | Email the username and password reset links (see Forgot username and password) |

## Database

PostgreSQL. Start it once with Docker (Docker Desktop must be running), before starting the app:

Note: If you don't have the docker desktop installed, then you need to go their website to install it.
https://www.docker.com/products/docker-desktop/ ~ to install(no need to create account within their application. Just download and choose the right version for your own machine: macOS, windows or linux)

After it has been set up and running, you then need to go into your complier terminal and run the command below!

```powershell
docker compose up -d
```

This creates a database `imagedescriber` (user `app`, password `app`) on port 5433. The app creates its
tables on first run. Accounts and saved descriptions live in the `pgdata` Docker volume. To stop the
database: `docker compose down`.

To use another PostgreSQL server, set `DB_URL` (for example `jdbc:postgresql://host:5432/dbname`),
`DB_USERNAME` and `DB_PASSWORD` before starting the app.

## Forgot username and password

Creating an account asks for an email address. The sign-in page links to **Forgot username?** and
**Forgot password?**.

- **With an email server** (set `SPRING_MAIL_HOST` and the other mail settings above, and `APP_BASE_URL` to the
  address people use, for example `http://localhost:8080`): the username is emailed, and so is a one-time link to
  choose a new password. The link works once and expires after 30 minutes. Only a hash of its token is stored.
- **Without one** (the default): the pages ask for the username and the sign-up email, and the new password is
  set when they match. The app needs no mail account to run.

Accounts made before the email field existed have no email, so they cannot use recovery.

## API

| Request | Needs sign-in | Does |
|---|---|---|
| `POST /api/auth/register` | no | Create an account (username, password, email) |
| `GET /api/auth/recovery`, `POST /api/auth/forgot-username`, `POST /api/auth/forgot-password` | no | Account recovery |
| `GET`, `POST /api/auth/reset-password` | no | Check an emailed reset link, then set the new password |
| `POST /api/auth/login`, `POST /api/auth/logout` | no | Sign in and out |
| `POST /api/analyze`, `GET /api/analyze/progress` | no | Describe a picture |
| `GET /api/account/me` | yes | Who is signed in |
| `GET`, `POST /api/descriptions`, `DELETE /api/descriptions/{id}` | yes | Saved descriptions |

Requests that change something must send the `XSRF-TOKEN` cookie back in an `X-XSRF-TOKEN` header.

## Differences from the JavaFX version

- Reading aloud uses the browser's voice instead of PowerShell or `say`.
- The File menu has no "Exit"; close the browser tab.
- Ctrl+R reads aloud only when there is a description; otherwise it reloads the page as usual.
