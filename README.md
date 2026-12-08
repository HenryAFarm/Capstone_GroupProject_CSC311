# Image Describer (React version)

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

You need Java 25 and Node.js. Commands are for PowerShell, from the project folder.

1. Build the screens (first time, and after changing anything in `frontend/`):

   ```powershell
   cd frontend
   npm install
   npm run build
   cd ..
   ```

2. Start the app. `mvnw` needs `JAVA_HOME`; point it at your Java 25 folder if it is not already set:

   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.5.0.2"
   .\mvnw.cmd spring-boot:run
   ```

3. Open <http://localhost:8080>.

In IntelliJ, run `BackendApplication` after step 1.

**While changing the screens**, leave the app running and start `npm run dev` in `frontend/`, then open
<http://localhost:5173>. Changes appear as you save.

## Tests

```powershell
.\mvnw.cmd test
```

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

## Note
If you have any AI in installed in your complier, it can do these steps for you!
Then the only thing you would need to do! Is to run the application and then open http://localhost:5173


## Settings (environment variables)

| Name | Effect |
|---|---|
| `FLORENCE_ENABLED=false` | Skip Florence-2 and use only the small model |
| `SERVER_ADDRESS=0.0.0.0` | Let other computers connect. Their photos are then sent over the network |
| `AZURE_SQL_URL`, `AZURE_SQL_USERNAME`, `AZURE_SQL_PASSWORD`, `DB_DIALECT` | Use Azure SQL (below) |

## Database

Embedded Apache Derby by default. It needs no setup: the app creates its files in a `data` folder on first run,
so each computer has its own accounts and saved descriptions.

To use Azure SQL Database instead, set these before starting the app:

- `AZURE_SQL_URL`, for example `jdbc:sqlserver://<server>.database.windows.net:1433;database=<db>;encrypt=true;trustServerCertificate=false;loginTimeout=30;`
- `AZURE_SQL_USERNAME`
- `AZURE_SQL_PASSWORD`
- `DB_DIALECT=org.hibernate.dialect.SQLServerDialect`

## API

| Request | Needs sign-in | Does |
|---|---|---|
| `POST /api/auth/register` | no | Create an account |
| `POST /api/auth/login`, `POST /api/auth/logout` | no | Sign in and out |
| `POST /api/analyze`, `GET /api/analyze/progress` | no | Describe a picture |
| `GET /api/account/me` | yes | Who is signed in |
| `GET`, `POST /api/descriptions`, `DELETE /api/descriptions/{id}` | yes | Saved descriptions |

Requests that change something must send the `XSRF-TOKEN` cookie back in an `X-XSRF-TOKEN` header.

## Differences from the JavaFX version

- Reading aloud uses the browser's voice instead of PowerShell or `say`.
- The File menu has no "Exit"; close the browser tab.
- Ctrl+R reads aloud only when there is a description; otherwise it reloads the page as usual.
