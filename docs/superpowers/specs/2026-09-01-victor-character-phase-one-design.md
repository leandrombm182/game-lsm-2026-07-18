# Victor Character & Phase-One Mock Screen — Design

## Goal

When the player finishes the story prologue (`StoryScreen`), the advance
button on the last slide should read "Iniciar o Jogo" instead of
"Concluir". Clicking it stops the menu music and transitions into a new
mock gameplay screen where the player character (Victor, sprites in
`assets/sprite_sheet/persons/victor.jpg`) can be moved around to test
movement mechanics: walking, crouching, and a sword attack, each driven
by keyboard input.

## Source Asset

`victor.jpg` is a hand-laid-out reference sheet (not a uniform grid
spritesheet) with 13 numbered movement groups, each containing one or
more frames labeled `F1`, `F2`, etc.:

1. Stand (Active) — 1 frame
2. Walking Poses — 8 frames
3. Crouching — 1 frame
4. Jumping — 3 frames
5. Fire Spell — 2 frames
6. Water Spell — 2 frames
7. Wind Spell — 2 frames
8. Earth Spell — 2 frames
9. Sword Attack Vertical — 1 frame
10. Sword Attack Horizontal — 1 frame
11. Defend — 1 frame
12. Fast Forward (Dash) — 1 frame
13. Take Damage — 4 frames

Groups 1–12 sit in a 4-column × 3-row macro grid; group 13 spans a
non-grid final row.

## Component 1: Sprite Slicing (`VictorSpriteSheet.kt`)

- Hardcode the 13 group cells as fractional rectangles of the sheet
  (stable layout boundaries, verified visually against the image).
- Within each cell, auto-detect individual character frames by finding
  connected regions of non-background pixels (background = the cream
  parchment color), reusing the approach already used in
  `FirstScreen.detectBands` for slicing `Main.png`, generalized to 2D
  blob detection.
- Filter out small blobs (printed labels like "F1", "9.", etc. — much
  smaller than a character silhouette) using a minimum blob size
  threshold.
- Sort remaining blobs in reading order (top row left→right, then next
  row) and assign sequentially as F1, F2, F3... per group. This avoids
  OCR'ing the printed frame numbers and tolerates the sheet's uneven
  spacing.
- Output: `Map<Movement, List<TextureRegion>>` covering all 13 groups,
  built once from the loaded `Texture`/`Pixmap`.

## Component 2: Character (`Player.kt`)

- Holds all 13 `Animation<TextureRegion>` instances built from the
  sliced frames (idle, walk, crouch, jump, 4 elemental spells, sword
  vertical, sword horizontal, defend, dash, take damage). Only idle,
  walk, crouch, and the two sword attack animations are driven by input
  in this phase; the rest exist on the character for future phases.
- State machine: `IDLE`, `WALKING`, `CROUCHING`, `ATTACKING`.
- `update(delta, input)`:
  - If `ATTACKING`: plays Sword-Vertical → Sword-Horizontal as a
    2-step combo; state doesn't change until the combo finishes.
  - Else if Shift is pressed: enter `ATTACKING`.
  - Else if Up arrow is held: `WALKING` — advances world position in
    the facing direction and plays the walk cycle.
  - Else if Down arrow is held: `CROUCHING` — stationary, plays the
    crouch pose.
  - Else: `IDLE`.
- Exposes current position and current `TextureRegion` for rendering.

**Key mapping (confirmed):** Up arrow = walk forward, Down arrow =
crouch, Shift = sword attack.

## Component 3: Mock Screen (`PhaseOneScreen.kt`)

- New `KtxScreen`, structurally similar to `StoryScreen`/`FirstScreen`
  (own `OrthographicCamera`, `ShapeRenderer`, `SpriteBatch`).
- Mock environment: flat placeholder only — solid sky-color rect, solid
  ground-color rect, a horizon line — drawn with `ShapeRenderer`. This
  is explicitly throwaway, for testing character mechanics only, not
  real level art (matches existing precedent of `StoryScreen`'s
  procedural mock slide art).
- Holds a `Player` instance anchored at a fixed ground height.
- `render()`: draws the mock background, then calls `player.update(...)`
  and draws the player's current frame via `SpriteBatch`.

## Component 4: Wiring Changes

- **`StoryScreen.kt`**: on the last slide, the next-button label reads
  "Iniciar o Jogo" instead of "Concluir". Clicking it on the last slide
  stops music (via `FirstScreen.stopMusic()`) and calls
  `game.setScreen<PhaseOneScreen>()` instead of returning to
  `FirstScreen`. Widen `nextButton` slightly if needed to fit the
  longer label without visual overlap.
- **`FirstScreen.kt`**:
  - Fix the `try hh{` typo (invalid Kotlin syntax, currently blocks
    compilation) — should be `try {`.
  - Add `fun stopMusic() { music?.stop() }` so `StoryScreen` can stop
    the menu music that keeps playing in the background across screen
    switches (existing behavior — `KtxGame` keeps screens alive, and
    `FirstScreen` never stops its own music on `hide()`). This is the
    only transition asked to stop it; menu music continuing through the
    story slides is left as-is.
- **`Main.kt`**: register `PhaseOneScreen` via `addScreen(...)`.

## Testing

- Manual verification via the `run` skill: launch the app, click
  through the story slides to the last one, confirm the button reads
  "Iniciar o Jogo", click it, confirm music stops and `PhaseOneScreen`
  loads with Victor visible on the mock ground.
- Manual keyboard test: Up arrow moves Victor and plays a walk cycle,
  Down arrow shows the crouch pose, Shift plays the sword combo.
- No automated test suite exists in this project for rendering/input
  behavior; this is exploratory/mock code, so manual testing is the
  verification method.

## Out of Scope

- Real collision/physics, level geometry, or enemy interaction — this
  is a movement-mechanics test bed only.
- Wiring the 9 unused movements (jump, 4 spells, defend, dash, take
  damage) to input — animations are built but not triggered yet.
- Horizontal-flip / facing-left support — Victor always faces the
  default sheet direction (right) for this phase.
