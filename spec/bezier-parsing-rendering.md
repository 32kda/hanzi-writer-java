# Bezier Path Parsing & Rendering — Specification

## 1. Overview

The HanziWriter JSON character data files contain two sources of geometric
stroke data:

| Field | Type | Description |
|-------|------|-------------|
| `strokes` | `String[]` | SVG path `d` attribute strings per stroke |
| `medians` | `Point[][]` | Pre-computed center-line polylines per stroke |

*Before this change:* Only `medians` were used. The SVG path strings in `strokes`
were stored on the `Stroke` object but never parsed.

*After this change:* Each stroke's SVG path is parsed into typed segment objects,
sampled into a polyline of points via De Casteljau subdivision (for bezier
curves) or linear interpolation (for lines/arcs), and these sampled points
replace the median points as the authoritative source for both rendering and
stroke matching. The median points serve as a fallback when path parsing fails.

## 2. File Layout

```
src/com/hanziwriter/
├── model/geometry/
│   ├── PathSegment.java        — Segment type interface + 10 concrete classes
│   ├── SvgPathParser.java      — SVG d-string → List<PathSegment>
│   └── PathSampler.java        — List<PathSegment> → List<Point> (polyline)
├── model/character/
│   └── Stroke.java             — Added parsedPath, parseSvgPath()
├── io/
│   └── CharacterParser.java    — Calls stroke.parseSvgPath() on load
└── ui/render/
    ├── StrokeRenderer.java      — Rendering abstraction
    └── PolylineStrokeRenderer.java  — Polyline implementation
```

## 3. Path Segment Type Hierarchy (`PathSegment.java`)

### Interface

```java
public interface PathSegment {
    <T> T accept(PathSegmentVisitor<T> visitor);
    Point getEndPoint();
}
```

### Visitor

```java
interface PathSegmentVisitor<T> {
    T visit(MoveTo seg);
    T visit(LineTo seg);
    T visit(HorizontalLineTo seg);
    T visit(VerticalLineTo seg);
    T visit(CubicCurve seg);
    T visit(SmoothCubicCurve seg);
    T visit(QuadraticCurve seg);
    T visit(SmoothQuadraticCurve seg);
    T visit(Arc seg);
    T visit(ClosePath seg);
}
```

### Segment classes (all package-private)

Segments with a `relative` flag store their coordinates in absolute form after
resolution (the parser resolves all coordinates to absolute during parsing).

| Class | Fields | SVG Command |
|-------|--------|-------------|
| `MoveTo` | `x, y` | `M` / `m` |
| `LineTo` | `x, y` | `L` / `l` |
| `HorizontalLineTo` | `x` | `H` / `h` |
| `VerticalLineTo` | `y` | `V` / `v` |
| `CubicCurve` | `cx1, cy1, cx2, cy2, x, y` | `C` / `c` |
| `SmoothCubicCurve` | `cx2, cy2, x, y` | `S` / `s` |
| `QuadraticCurve` | `cx, cy, x, y` | `Q` / `q` |
| `SmoothQuadraticCurve` | `x, y` | `T` / `t` |
| `Arc` | `rx, ry, xAxisRot, largeArc, sweep, x, y` | `A` / `a` |
| `ClosePath` | (none, but has `relative` flag) | `Z` / `z` |

### Helper method

```java
static List<Point> collectPoints(List<PathSegment> segments)
```

Walks the segment list and produces a coarse polyline: for each non-MoveTo,
non-ClosePath segment, emits the current point and the segment's endpoint.
Only used for pre-path-sampling point extraction; the primary sampling is done
by `PathSampler`.

## 4. SVG Path Parser (`SvgPathParser.java`)

### Entry point

```java
public static List<PathSegment> parse(String pathData)
```

Returns an empty list for `null` or blank input.

### Tokenization

The tokenizer scans the input string character-by-character and produces a list
of `Token` objects, each with a `COMMAND` or `NUMBER` type.

- **Command characters:** `M, m, L, l, H, h, V, v, C, c, S, s, Q, q, T, t, A,
  a, Z, z`
- **Number characters:** `0-9`, `.`, `-` (at start of number)
- **Scientific notation:** `e` / `E` are passed through as part of numbers
- **Separators:** Commas, spaces, and other non-command/non-number characters
  act as token delimiters
- **Negative sign handling:** A `-` encountered while building a number is
  treated as a new number start (the current number is flushed, then `-` begins
  a new one)

### Coordinate Resolution

The parser walks the token list and processes commands in order:

1. **State maintained:**
    - `cx, cy` — current cursor position
    - `prevCx, prevCy` — previous control point (for `S`/`s`/`T`/`t` reflection)
    - `currentCmd` — last explicit command (for implicit continuation)

2. **Implicit `L` after `M`:** After an `M` with more coordinate pairs, the
   parser sets `currentCmd` to `L` (or `l` if relative), so subsequent
   coordinate pairs without a command letter are treated as line-to.

3. **Absolute vs. relative:** Lowercase commands are computed by adding their
   coordinate values to `cx`/`cy`. Uppercase commands use their values as-is.

4. **Reflected control points (`S`/`T`):** The first control point of a smooth
   cubic or quadratic curve is calculated as:

   ```
   cp_reflected = current + (current - prevControl)
   ```

5. **Arc parameters:** `A` expects 7 parameters per command: `rx, ry, xAxisRot,
   largeArcFlag, sweepFlag, x, y`. The boolean flags are determined by `!= 0`.

6. **Empty coordinates:** `readArgs` reads up to `count` number tokens,
   returning 0 for missing values (unusual in well-formed data, but handled
   without crashing).

### Command Dispatch Table

| Cmd | Args | Segment Emitted | `prevCx, prevCy` Set To |
|-----|------|-----------------|------------------------|
| `M` | 2 | `MoveTo` | `cx, cy` |
| `L` | 2 | `LineTo` | (unchanged) |
| `H` | 1 | `HorizontalLineTo` | (unchanged) |
| `V` | 1 | `VerticalLineTo` | (unchanged) |
| `C` | 6 | `CubicCurve` | `cx2, cy2` |
| `S` | 4 | `CubicCurve` (reflected) | `cx2, cy2` |
| `Q` | 4 | `QuadraticCurve` | `qc, qcy` |
| `T` | 2 | `QuadraticCurve` (reflected) | `qcx, qcy` |
| `A` | 7 | `Arc` | (unchanged) |
| `Z` | 0 | `ClosePath` | (unchanged) |

## 5. Path Sampler (`PathSampler.java`)

### Entry point

```java
public static List<Point> sample(List<PathSegment> segments, int segmentsPerCurve)
```

Returns an empty list for `null` or empty input.

### Per-segment sampling logic

The sampler walks segments sequentially, maintaining `current` position and
`prevControl` (for smooth-curve reflection).

#### `MoveTo`
Set `current = (x, y)`, `prevControl = current`, add `current` to result.

#### `LineTo`, `HorizontalLineTo`, `VerticalLineTo`
Only the endpoint is added to the result (straight segments need no
subdivision; the gap is filled implicitly by the polyline connect).
```
result.add(end)
current = end
```

#### `CubicCurve`
De Casteljau subdivision into `segmentsPerCurve + 1` points (0.0 to 1.0):
```java
for i in 0..segmentsPerCurve:
    t = i / segmentsPerCurve
    u = 1 - t
    x = u³·p0.x + 3u²t·p1.x + 3ut²·p2.x + t³·p3.x
    y = u³·p0.y + 3u²t·p1.y + 3ut²·p2.y + t³·p3.y
    result.add(x, y)
```
`result[0]` is skipped (it equals `current`), so only the interpolated
intermediate points and the endpoint are appended. `prevControl` is set to
`cp2` for subsequent smooth-curve reflection.

#### `SmoothCubicCurve`
`cp1` is computed via `reflectControl(current, prevControl)`:
```
cp1 = current + (current - prevControl)
```
Then sampled identically to `CubicCurve`.

#### `QuadraticCurve`
```java
for i in 0..segmentsPerCurve:
    t = i / segmentsPerCurve
    u = 1 - t
    x = u²·p0.x + 2ut·p1.x + t²·p2.x
    y = u²·p0.y + 2ut·p1.y + t²·p2.y
    result.add(x, y)
```

#### `SmoothQuadraticCurve`
`cp` is computed via `reflectControl(current, prevControl)`, then sampled
identically to `QuadraticCurve`.

#### `Arc`
Currently approximated as a straight line from `current` to endpoint with
`segmentsPerCurve` intermediate points (linear interpolation). This is the
weakest part of the sampler and a candidate for a proper elliptical-arc
implementation (see [Appendix A](#appendix-a-future-arc-improvement)).

```java
for i in 1..segmentsPerCurve:
    t = i / segmentsPerCurve
    x = start.x + (end.x - start.x) * t
    y = start.y + (end.y - start.y) * t
    result.add(x, y)
```

#### `ClosePath`
Adds the `moveToPos` (the position from the most recent `MoveTo`) to the
result and resets `current` there.

### Post-processing

After all segments are sampled, `removeNearDuplicates` collapses consecutive
points closer than 0.5 units:

```java
result.add(points[0])
for i in 1..points.length - 1:
    if distance(points[i], points[i-1]) > 0.5:
        result.add(points[i])
```

### Public sampling utilities

```java
public static List<Point> sampleCubicBezier(Point p0, Point p1, Point p2, Point p3, int segments)
public static List<Point> sampleQuadraticBezier(Point p0, Point p1, Point p2, int segments)
```

These are `public` and `static` to allow unit testing and direct use by future
`GeneralPath`-based renderers that may need to iterate curve segments.

## 6. Integration into Stroke (`Stroke.java`)

### New fields

```java
private List<PathSegment> parsedPath;
```

### New methods

```java
public boolean parseSvgPath(int segmentsPerCurve)
```

1. If `svgPath` is `null` or empty, returns `false`.
2. Calls `SvgPathParser.parse(svgPath)`.
3. If parsing returns an empty list, returns `false`.
4. Calls `PathSampler.sample(parsedPath, segmentsPerCurve)`.
5. If sampling returns fewer than 2 points, returns `false`.
6. Otherwise: replaces `this.points` with the sampled points, calls
   `recomputeDerivedData()` (which recalculates `vectors`, `startingPoint`,
   `endingPoint`, and `length` from the new points), and returns `true`.

```java
public List<PathSegment> getParsedPath()
```

Returns the parsed segments (may be `null` if `parseSvgPath` was never called
or failed). Intended for use by a future `GeneralPath`-based renderer that
drives `java.awt.geom.GeneralPath.append()` with the actual curve segments.

### Lifecycle

```
Stroke constructed ──→ median points set, recomputeDerivedData()
    ↓
setSvgPath(path)    ──→ raw string stored
    ↓
parseSvgPath(N)     ──→ points replaced with path-sampled points
                          vectors/length/start/end recomputed from new points
    ↓
Stroke.getPoints()  ──→ returns path-sampled points (transparent to consumers)
Stroke.getParsedPath() ──→ returns typed segments (for GeneralPath rendering)
```

### Backward compatibility

- If `parseSvgPath()` is never called, `points` remains the median data.
- If `parseSvgPath()` fails (malformed path, sampling produces <2 points),
  the median `points` are preserved and the error is logged.
- `getPoints()` callers (`StrokeMatcher`, `HanziWriterPanel`) are unaffected.

## 7. Rendering Abstraction (`StrokeRenderer.java`)

### Interface

```java
public interface StrokeRenderer {
    void drawWhole(Graphics2D g2, List<Point> points,
                   double opacity, int strokeWidth);
    void drawPortion(Graphics2D g2, List<Point> points,
                     double portion);
}
```

- `points` are already transformed to screen space (caller's responsibility).
- `portion` is in [0, 1], indicating what fraction of the stroke length to
  draw from the start.

## 8. Polyline Renderer (`PolylineStrokeRenderer.java`)

### `drawWhole`

Builds a `GeneralPath` with `moveTo` + `lineTo` for each point, then draws
with the given stroke width and opacity.

```java
if (points.size() < 2) return;
GeneralPath path = new GeneralPath();
path.moveTo(points[0]);
for (i = 1..) path.lineTo(points[i]);
g2.setComposite(AlphaComposite.SRC_OVER, opacity);
g2.draw(path);
```

### `drawPortion`

Computes the cumulative length along the polyline, draws segments until the
cumulative length exceeds `totalLength * portion`, then partial-draws the
final segment using `extendPointOnLine`.

```
targetLength = totalLength * portion
for each segment:
    if currentLength + segmentLength ≤ targetLength:
        draw full segment
    else:
        remaining = targetLength - currentLength
        partial = extendPointOnLine(segmentStart, segmentEnd, remaining)
        draw lineTo(partial)
        break
```

## 9. Panel Integration (`HanziWriterPanel.java`)

### Changes

1. **Added `strokeRenderer` field** — defaults to `PolylineStrokeRenderer` in
   the constructor.

2. **Added `setStrokeRenderer(StrokeRenderer)`** — allows swapping the renderer
   at runtime (for future `BezierStrokeRenderer` swap-in).

3. **Replaced inline `drawStroke()` and `drawStrokeWithPortion()`** with calls
   to `strokeRenderer.drawWhole()` and `strokeRenderer.drawPortion()`.

4. **All rendering call sites** (`drawOutline`, `drawCharacter`,
   `drawHighlight`, `drawUserStroke`) now transform points to screen space and
   delegate to the renderer. The renderer never needs to know about character
   vs. screen coordinates.

## 10. Character Parser Integration (`CharacterParser.java`)

After constructing each `Stroke` object from JSON:

```java
stroke.setSvgPath(svgPathString);
stroke.parseSvgPath(12);  // 12 segments per curve
```

The default resolution of 12 segments per curve was chosen empirically:
- Produces smooth-looking curves on screen
- Provides enough points for accurate Frechet distance computation in stroke
  matching
- Keeps polyline size manageable for performance

## 11. Data Flow Diagram

```
JSON file
    │
    ├── strokes[] ──→ SvgPathParser.parse() ──→ List<PathSegment>
    │                                                 │
    │                                                 ▼
    │                                          PathSampler.sample()
    │                                                 │
    │                                                 ▼
    ├── medians[] ──→ Stroke.points (fallback) ◄──── List<Point> (primary)
    │                                                 │
    ▼                                                  ▼
CharacterParser                                Stroke.recomputeDerivedData()
    │                                                 │
    ▼                                                 ▼
Character ────────────▶ Stroke.getPoints() ───▶ StrokeMatcher (matching)
                              │
                              ▼
                     HanziWriterPanel.transformPoints()
                              │
                              ▼
                     StrokeRenderer.drawWhole/drawPortion()
                              │
                              ▼
                     Graphics2D (screen)
```

## 12. Future GeneralPath Renderer

To replace polyline rendering with true curve rendering, implement:

```java
public class BezierStrokeRenderer implements StrokeRenderer {
    @Override
    public void drawWhole(Graphics2D g2, List<Point> points,
                          double opacity, int strokeWidth) {
        // UNUSED — requires access to Stroke.getParsedPath()
    }

    public void drawBezierStroke(Graphics2D g2, Stroke stroke,
                                  double opacity, int strokeWidth) {
        GeneralPath path = new GeneralPath();
        for (PathSegment seg : stroke.getParsedPath()) {
            seg.accept(new PathSegmentVisitor<Void>() {
                Void visit(MoveTo m)  { path.moveTo(m.x, m.y); return null; }
                Void visit(LineTo l)  { path.lineTo(l.x, l.y); return null; }
                Void visit(CubicCurve c) {
                    path.curveTo(c.cx1, c.cy1, c.cx2, c.cy2, c.x, c.y);
                    return null;
                }
                // ... etc for QuadraticCurve, Arc, ClosePath ...
            });
        }
        g2.draw(path);
    }
}
```

Then swap at the panel level:

```java
panel.setStrokeRenderer(new BezierStrokeRenderer());
```

Note: `drawPortion` for bezier curves would need arc-length parameterization
(sampling-based or analytic) instead of the current polyline length method.

## 13. Error Handling

| Scenario | Behavior |
|----------|----------|
| Malformed SVG path string | `SvgPathParser.parse()` returns partial results (segments parsed before error). `Stroke.parseSvgPath()` logs exception, keeps median points, returns `false`. |
| Empty SVG path | `SvgPathParser.parse()` returns empty list. `Stroke.parseSvgPath()` returns `false`. |
| Sampling produces <2 points | `Stroke.parseSvgPath()` returns `false`, median points preserved. |
| `null` SVG path | `Stroke.parseSvgPath()` returns `false` immediately. |
| No `medians` in JSON and path parsing fails | `Stroke` has no usable `points`; rendering and matching may produce degraded output. `CharacterParser` currently requires `medians`. |

## 14. Testing

### Unit tests (53 total, 0 failures)

| Test class | Tests | What it covers |
|-----------|-------|----------------|
| `SvgPathParserTest` | 13 | All command types (M, L, H, V, C, S, Q, T, A, Z), absolute vs. relative, implicit `L` after `M`, smooth-curve reflection, empty/null input |
| `PathSamplerTest` | 7 | Line sampling, cubic/quadratic De Casteljau, multi-segment paths, empty input, complex path (Q + T), correctness (flat horizontal line produces all y=0) |
| `StrokeTest` | 4 | `parseSvgPath()` success/failure, path-sampled points replace medians, stroke properties (radical, index, start/end, length, vectors) after path parsing |
| `StrokeMatcherTest` | 8 | Match/no-match decisions still work with path-sampled points (backward compat) |
| `HanziWriterPanelTest` | 7 | Rendering and quiz still work with `PolylineStrokeRenderer` |
| `GeometryUtilsTest` | 14 | Unchanged | 

## Appendix A: Future Arc Improvement

The current arc approximation uses simple linear interpolation between start
and end points. A proper elliptical arc implementation should:

1. Convert endpoint to center parameterization per SVG spec (elliptical arc
   parameter conversion — see [SVG 2 §9.3.7](https://www.w3.org/TR/SVG/implnote.html#ArcConversionEndpointToCenter))
2. Sample the arc in angular space at uniform angle increments
3. Convert each angle sample to a point via center parameterization

This would produce accurate curved arcs instead of the current chord
approximation. The `Arc` segment type already stores all required parameters.
The `approximateArc` method in `PathSampler` is the only code needing change.