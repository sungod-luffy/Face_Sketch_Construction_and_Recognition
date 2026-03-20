# Face Sketch Construction and Recognition

JavaFX desktop application for constructing a face sketch from reusable facial components (eyes, hair, nose, etc.) and performing sketch-to-face recognition against a small dataset.

## What this project does

The app has two main workflows:

1. **Sketch Designer**: build a composite face sketch by selecting facial elements from a toolkit, placing them on a canvas, and dragging them to align.
2. **Recognition**: upload (or drag & drop) a sketch image and find the closest match from a local dataset of `sketch` and `face` images.

At startup the application shows a splash screen, then a login screen with email/password + OTP verification, and finally a main menu that links to the two workflows.

## Run

From the project root:

```bash
ant run
```

## Requirements

- **Java 8 (JDK 1.8)** with JavaFX included (this is a JavaFX 8-era NetBeans/Ant project).
- **Apache Ant**.
- Included libraries under `lib/` (notably `sqlite-jdbc`, `mail`, and `activation`) are referenced by the project configuration.

## How recognition works (high level)

Recognition is intentionally lightweight and does **not** use an external ML framework.

- On load, the app builds an index from a local data directory containing paired images.
- Each sketch is converted to a **64-bit difference hash (dHash)**.
- For an uploaded sketch, the closest indexed sketch hash is found by **Hamming distance**.
- A match is accepted only if the distance is below a threshold (currently `12`).

This approach works best for demo datasets where sketches/faces are consistently formatted.

## Data and assets

### Recognition dataset

The recognition screen expects a data directory containing:

```
src/thirdeye/v2/data/
	faces/    # face photos
	sketches/ # sketch images
```

Rules:

- Files must be image formats such as `.png`, `.jpg`, `.jpeg`, `.gif`.
- A sketch and face are considered a pair when their **base filenames match** (after normalization).
	- Example: `f-001.png` in `sketches/` pairs with `f-001.jpg` in `faces/`.

### Sketch Designer elements

The Sketch Designer uses prebuilt “parts” stored under:

```
src/thirdeye/v2/elements/sketch elements/
	eyebrows/
	eyes/
	hair/
	head/
	lips/
	more/
	mustach/
	nose/
```

### Output

When you save a sketch from the designer, the app opens a Save dialog and suggests an initial output directory if available:

- `src/thirdeye/v2/elements/output/` (preferred when running from source)
- `build/classes/thirdeye/v2/elements/output/` (fallback)

You can save anywhere via the dialog; the default file name is `sketch.png`.

## App screens (quick tour)

- **Splash** → waits briefly, then opens Login.
- **Login** → email/password check against a local SQLite DB, then OTP verification.
- **Menu** → choose:
	- **Sketch Designer** (opens `dashboard.fxml`)
	- **Recognition** (opens `upload_sketch.fxml`)

## Login / SQLite notes

Login uses a local SQLite database file named `login.sqlite` and queries a table named `login_data` for email/password validation.

The OTP email feature uses SMTP settings defined in the login controller. If you want OTP email to work, update the SMTP configuration to your own credentials and settings (do not commit secrets).

If you only need the sketch/recognition features for a demo, you can adjust the navigation flow in the controllers/FXML to bypass login.

## Project structure

- `src/thirdeye/v2/` — Java source (JavaFX `Application`, controllers, recognition matcher).
- `src/thirdeye/v2/*.fxml` — JavaFX layouts.
- `src/thirdeye/v2/*.css` — UI styling.
- `src/thirdeye/v2/data/` — sample dataset location (faces/sketches).
- `src/thirdeye/v2/elements/` — sketch element assets and output folder.
- `docs/uml/` — UML diagrams and design docs.
- `build.xml`, `nbproject/` — Ant/NetBeans project configuration.

## Troubleshooting

- **JavaFX not found**: use **JDK 8** (JavaFX is bundled). If using a newer JDK, you’ll need to add OpenJFX and update the Ant project configuration.
- **No matches found**: ensure there are valid paired images under `src/thirdeye/v2/data/faces` and `src/thirdeye/v2/data/sketches` with matching base filenames.
- **Model load failed** on recognition screen: typically means the `data/` folders are missing, empty, or contain unsupported/unreadable images.

