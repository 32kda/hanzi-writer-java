# HanziWriter Java

A Swing-based Chinese character writing practice tool. Users draw strokes with the mouse and receive real-time feedback on correctness, direction, and shape.
Java port of https://github.com/chanind/hanzi-writer

<img width="481" height="485" alt="application" src="https://github.com/user-attachments/assets/b46e632a-c3f6-4b73-b468-258bc0e2e118" />


## Architecture

The project follows a three-layer architecture designed to isolate platform-specific code from domain logic for easy Android migration later.

```
┌──────────────────────────────────────────────────────────────┐
│  UI Layer (com.hanziwriter.ui)                               │
│  HanziWriterFrame    HanziWriterPanel                        │
│  (Swing window,      (custom JPanel: rendering, input,       │
│   controls, menus)    quiz session orchestration)            │
├──────────────────────────────────────────────────────────────┤
│  Model Layer (com.hanziwriter.model)                         │
│                                                              │
│  character/          geometry/            quiz/              │
│  Character Stroke    Point GeometryUtils  Quiz StrokeMatcher │
│                                           CharacterSet       │
│                                                              │
│  state/                                                      │
│  Color RenderState                                           │
├──────────────────────────────────────────────────────────────┤
│  IO Layer (com.hanziwriter.io)                               │
│  CharacterParser        CharacterSetManager                  │
│  (reads JSON from disk, (discovers sets, picks random chars) │
│   parses into model)                                         │
└──────────────────────────────────────────────────────────────┘
       │
       ▼
   data/  ───  ~9,579 JSON character files
   data/sets/ ─ character set manifests (e.g., hsk1)
```

### IO Layer

Parses and discovers data on disk. Has no Swing or UI dependency.

| Class | Responsibility |
|-------|---------------|
| `CharacterParser` | Reads a character JSON file from `data/{symbol}.json` and deserializes it into `Character` + `Stroke` objects via Gson. Falls back to `data/u{hex}.json` if the symbol-based file is not found. |
| `CharacterSetManager` | Scans `data/sets/` for available character sets. Loads a set's `characters.json` manifest. Resolves individual character data files via `CharacterParser`. Picks N random characters from a set for quiz sessions. |

### Model Layer

Pure domain logic with no UI dependency. All objects are plain Java.

**`com.hanziwriter.model.character`**

| Class | Responsibility |
|-------|---------------|
| `Character` | Holds a Chinese character symbol and its ordered list of `Stroke` objects. |
| `Stroke` | Contains SVG path string, median center-line points, vectors for direction analysis, position (starting/ending points), and computed geometric properties (length, bounding box). |

**`com.hanziwriter.model.geometry`**

| Class | Responsibility |
|-------|---------------|
| `Point` | Immutable 2D point with vector arithmetic. |
| `GeometryUtils` | Static utility methods: Euclidean distance, path length, cosine similarity, edge vectors, duplicate stripping, Frechet distance, curve normalization, rotation, subdivision, and `shapeFit()` — a leniency-tolerant shape comparison. |

**`com.hanziwriter.model.quiz`**

| Class | Responsibility |
|-------|---------------|
| `Quiz` | State machine for a single-character writing quiz. Tracks current stroke index, accumulates user input via `startUserStroke()` / `continueUserStroke()` / `endUserStroke()`, delegates matching to `StrokeMatcher`, fires callbacks (`onCorrectStroke`, `onMistake`, `onComplete`), and updates `RenderState`. |
| `StrokeMatcher` | Compares user-drawn points against a reference stroke. Checks four criteria: start/end proximity, direction similarity (cosine similarity against edge vectors), shape fit (Frechet distance), and length ratio. Detects backwards strokes by reversing input and re-checking. |
| `CharacterSet` | Value object: a set name + list of character symbol strings. |
| `QuizResult` | Result of a stroke attempt: character symbol, stroke number, mistake counts, backwards flag, correct/incorrect. |
| `QuizOptions` | Configuration for a quiz session: leniency, stroke fade duration, backwards stroke acceptance policy, hint after N misses, and callback consumers. |

**`com.hanziwriter.model.state`**

| Class | Responsibility |
|-------|---------------|
| `Color` | RGBA color model with hex/rgb/rgba string parsing and `java.awt.Color` conversion. |
| `RenderState` | Controls per-layer (main, outline, highlight) and per-stroke opacity and display portion. Manages color scheme (drawing color, stroke color, outline color, radical color, highlight color). Used by both the quiz engine and the renderer. |

### UI Layer

Swing-based rendering and interaction. Depends on the Model layer.

| Class | Responsibility |
|-------|---------------|
| `HanziWriterPanel` | Custom `JPanel` that renders characters via Java 2D (`Graphics2D`). Handles mouse events (press/drag/release), transforms screen coordinates to character coordinate space, orchestrates quiz sessions (both single and multi-character), and provides utility display modes (`showCharacter`, `hideCharacter`, `animateCharacter`). |
| `HanziWriterFrame` | Main application window. Toolbar with character input field, Load/Show/Hide/Animate/Quiz buttons, character set selector (JComboBox). Manages quiz session lifecycle: picks random characters from selected set, starts session, and displays results dialog. |

## Data Format

Character data files live under `java/data/`. Each file is named `{symbol}.json` (e.g., `人.json`) with a fallback to `u{hex}.json` (e.g., `u4eba.json`).

```json
{
  "strokes": ["M 200 450 L 824 450"],
  "medians": [[[512, 450], [200, 450], [824, 450]]]
}
```

- **`strokes`** — SVG path `d` strings, one per stroke
- **`medians`** — Array of stroke median point arrays (center-line paths used for matching)
- **`radStrokes`** (optional) — Indices of strokes belonging to the character's radical

### Character Sets

Character sets define curated groups of characters for quiz generation:

```
data/sets/<name>/characters.json
```

```json
["人", "大", "天", "一", "二", "三"]
```

## Quiz Pipeline

```
User draws stroke with mouse
         │
         ▼
HanziWriterPanel.handleMouseReleased()
         │
         ▼
Quiz.endUserStroke()
         │
         ▼
StrokeMatcher.checkMatch(userPoints, character, strokeNum, leniency)
  ├─ startAndEndMatches()  — are start/end points close to the reference?
  ├─ directionMatches()    — do edge vectors share direction (cosine similarity)?
  ├─ shapeMatches()        — does Frechet distance fall within tolerance?
  └─ lengthMatches()       — is the stroke long enough?
         │
         ▼
  If all pass → mark stroke complete, advance to next stroke
  If none pass → try reversed points (backwards detection)
  If reversed matches → isStrokeBackwards = true
         │
         ▼
Quiz.fires onCorrectStroke / onMistake / onComplete callbacks
         │
         ▼
RenderState updated → panel repaints
```

For multi-character quiz sessions, `HanziWriterPanel` loops through characters, loading each one sequentially with a 1-second pause after completion, and tracks per-character stats (`CharQuizResult`).

## Testing

### Unit Tests (JUnit 5, 3 test classes, 25+ tests)

| Test class | What it covers |
|-----------|----------------|
| `GeometryUtilsTest` | 13 tests: distance, length, cosine similarity, Frechet distance, shape fit, curve normalization, rotation, outlining, parallel point filtering, point extension |
| `StrokeMatcherTest` | 8 tests: exact match, noisy match, backwards stroke detection, quiz progression, rejection of wrong strokes |
| `HanziWriterPanelTest` | 7 tests: character loading, show/hide opacity, mouse input simulation, full quiz lifecycle with noisy mouse events |

### Monkey Test

`MonkeyTest` (standalone main method) loads every `.json` file in `data/`, simulates drawing all strokes with up to 25px of random noise at leniency 8.0, and verifies the quiz accepts every stroke. Exercises all ~9,578 character data files.

Run: `mvn exec:java -Dexec.mainClass="com.hanziwriter.MonkeyTest"`

### Running Tests

```bash
# All JUnit tests
mvn test

# Single test class
mvn test -Dtest=StrokeMatcherTest

# Monkey test (full data validation)
mvn exec:java -Dexec.mainClass="com.hanziwriter.MonkeyTest"
```

## Building

```bash
# Compile
mvn compile

# Package JAR with dependencies
mvn package

# Run application
mvn exec:java

# Or after packaging
java -jar target/hanzi-writer-java-1.0.0.jar
```

## Dependencies

| Dependency | Version | Purpose |
|-----------|---------|---------|
| Gson | 2.10.1 | JSON parsing for character data files |
| JUnit Jupiter | 5.10.1 | Test framework |
| Mockito | 5.8.0 | Test mocking |

## Project Structure

```
java/
├── pom.xml
├── data/
│   ├── all.json
│   ├── sets/
│   │   └── hsk1/
│   │       └── characters.json
│   └── *.json (~9,579 character data files)
├── src/
│   └── com/hanziwriter/
│       ├── Main.java
│       ├── io/            (data access)
│       ├── model/
│       │   ├── character/ (domain objects)
│       │   ├── geometry/  (math utilities)
│       │   ├── quiz/      (quiz engine)
│       │   └── state/     (render state)
│       └── ui/            (Swing interface)
└── test/
    └── com/hanziwriter/
        ├── MonkeyTest.java
        ├── model/geometry/GeometryUtilsTest.java
        ├── model/quiz/StrokeMatcherTest.java
        └── ui/HanziWriterPanelTest.java
```

## Quick start

Key usage scenario is starting Main.java and choosing Quiz in the top right corner of a form. Will suggest you to write 10 characters and show statisctics on finish.

## Plans
Porting to Android
