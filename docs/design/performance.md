# Performance

How fast the simulation and the drawing are, how it is measured and what the numbers are (item C4.2 of the
[operating program](../plan/07-programma-operativo.md); risks R4, performance on phones, and R6, the lost graphics context, of the
[roadmap](../plan/06-roadmap-rischi-backlog.md)). The numbers of the CI compare one change with the last; they do not say "60 frames a
second on a phone": only the owner's phone says that.

## The budgets

The tests fail when a change makes the game many times slower. The budgets are wide on purpose: the machines of the CI are shared and
their speed changes from run to run, so a budget is tens of times the time measured (the numbers below), and still within a frame at
60 Hz (16.7 ms) for a chunk.

| What | How it is measured | Budget |
|---|---|---|
| Loading the base pack | Median of five complete loads, once through the generated document index and once through the compatible document scan on the same JSON files | The indexed load must be faster; both times are printed by the desktop and Android CI performance tests |
| Looking up a baked texture | Median of five runs of 200,000 lookups in a 256-entry cache, comparing the former concatenated string identity with the structured recipe, variant and bucket identity | Informational; printed by the desktop and Android CI performance tests |
| Combat/world setup before the first frame | One complete `loadCombatSetup` for Ren in the streamed world (seed 42), including streamed enemy definitions | Informational; printed by the desktop and Android CI performance tests |
| Generating a chunk of the world (spec 09) | 300 chunks generated anew, in windows of 5 x 5 chunks far from each other, after 100 chunks to warm up | 25 ms a chunk |
| A tick of the simulation (spec 03) | 600 ticks of Ren walking east through the streamed world (seed 42), after 120 ticks to warm up | 4 ms a tick |
| The textures of a level of quality (spec 13, "Quality") | every recipe of the art of the pack baked once at the largest bucket of the level, four bytes a pixel | low 32 MiB, normal 128 MiB, high 512 MiB |

### Android and desktop frame and resource pipeline

Both clients now index vector edges into the 4x sub-scanlines they can actually cross, rather than testing every edge on every sub-scanline of the bitmap. Reusable per-edge crossing records avoid allocating a new object for each edge/sample pair. The normative sample positions, crossing expression, sort order, winding and coverage calculations remain unchanged. The effect on large noisy ground recipes is not claimed until verified by device/CI measurements.

Both clients now parse and rasterize vector art on two bounded background workers. At most eight recipes are queued, being rasterized,
or waiting for texture upload; this bounds intermediate bitmap memory while allowing more than one CPU core to prepare the first scene.
The current protagonist's rig art is prefetched before the first gameplay frame, so its body parts are not left behind the ground and
prop textures. Both clients also refresh a nearest-first prefetch of the visible ground, higher-ranked blend neighbours, nearby props
and living enemies when the view or loaded chunk set changes and at least every half-second. Newly requested art can still appear
progressively while it is being baked; this prioritizes what is on screen without changing the cost of an individual raster recipe.

Graphics objects are created only on the owning render thread: managed OpenGL textures on Android and SDL textures on desktop. Both
clients admit uploads within a 3 ms per-frame budget; one indivisible upload can exceed that budget, and its maximum is recorded
separately. The unlimited first-frame warm-up has been removed on both clients. The desktop cache also uses the same bounded worker,
completion queue and deferred-key policy as Android.

Startup and world preparation no longer occupy the frame loop. Android loads the pack/assets and prepares the CPU font atlas on
a worker, then uploads the font and creates graphics resources on the render thread. Combat setup, initial chunk-window construction
and save restoration run on a separate worker while a loading screen is drawn. Desktop creates its window first, then loads the pack and
data on a worker while SDL continues to pump events and present a loading screen; combat setup, world creation, initial chunk window and
save restoration use a second background task. Both clients start chunk prefetch after restoration and around the actual restored player
position, rather than spending the first prefetch around an unused spawn.

The Android combat setup filters the document index by quest/dialogue path before reading file contents, rather than reading all
indexed documents and discarding non-story files. Static talent, chest and home tables are parsed once per setup. A regression test
ensures unused art documents are not read during setup; both CI performance reports now print combat/setup time as well.

Autosaves capture a coherent world snapshot on the main/game thread, then serialize and write the profile and save files on a worker.
Operations that must preserve slot ordering (pause, disposal, leaving a game, switching/reusing a slot, quick load/save and final save)
wait for the pending write. The existing atomic temporary-file-and-move behaviour is retained.

Android selects high quality automatically only when the maximum Java heap is at least 384 MiB; players may still choose another quality
in Settings. This is conservative because the high art set alone is about 196 MiB at 256, before accounting for the retained pixmap and
GPU texture copies and the rest of the app.

### Frame-time breakdown

Both renderers report the expensive visual stages separately: world scene (tiles, ground blending, props, characters and floating
text), atmosphere, dynamic lights, ambience and interface. Texture summaries report end-to-end bake jobs and render-thread uploads separately,
including average and maximum duration, outstanding work, failures and deferred requests. The end-to-end `raster_*` time includes
reading the art document, parsing its recipe and rasterizing its pixels. New `parse_*` and `rasterize_*` metrics split those phases,
and `rasterize_slowest_key` identifies the slowest recipe, variant and pixel bucket in each diagnostic window. These measurements are deliberately kept
separate from simulation tick time: a fast tick does not imply a fast frame.

The Android light renderer groups light definitions by art once, then checks only the matching definitions for each visible prop.
Desktop does the same lookup and batches all visible light gradients into a single geometry submission. Neither optimisation removes
the lighting effect or lowers the selected graphics quality.

The tests are `desktop/tests/performance_test.cpp` (Catch2, run by `ctest` with the other unit tests) and
`android/core/src/test/.../core/PerformanceTest.kt` (JUnit, run by `gradle :core:test` on the JVM); both print complete combat/setup
time as an informational metric as well as chunk and tick time. Android also checks that combat setup does not read art documents it
does not use. The budget of the textures is checked in the reference (`tools/tests/test_content.py`). Each writes a line of numbers to
`performance.txt` in the folder of its build, and the CI prints it in the step "The numbers of the performance test" of `ci-desktop`
and `ci-android`.

The cache-key measurement isolates map lookup and key construction from rasterization and GPU upload; it is a comparison of the two
client implementations, not a frame-time estimate. The pack measurement compares the generated index with the legacy scan in the same run. Both paths load the same localization and
numeric tables and produce the same document map; the scan path exists for older and third-party packs. The reported medians provide a
direct comparison without treating software-rendered emulator frame times as phone performance.

## The numbers of the CI

<!-- The numbers below are copied from the step "The numbers of the performance test" of a CI run; refresh them when a change
     makes the generation or the tick faster or slower on purpose. -->

| Run | Client | A chunk | A tick |
|---|---|---|---|
| 25 November 2026, pull request of C4.2 | desktop, Windows MSVC (`windows-2022`) | 0.675 ms | 0.024 ms |
| | desktop, Linux GCC (`ubuntu-24.04`) | 0.409 ms | 0.013 ms |
| | Android core on the JVM (`ubuntu-24.04`, JDK 17) | 0.703 ms | 0.126 ms |
| 29 December 2026, PR #298 (`ci-desktop` / `ci-android`) | desktop, Windows MSVC (`windows-2022`) | 0.633 ms | 0.023 ms |
| | desktop, Linux GCC (`ubuntu-24.04`) | 0.414 ms | 0.014 ms |
| 31 December 2026, commit `1afe78a` (`ci-desktop`) | desktop, Windows MSVC (`windows-2022`) | 0.670 ms | 0.024 ms |
| | desktop, Linux GCC (`ubuntu-24.04`) | 0.410 ms | 0.014 ms |
| | Android core on the JVM (`ubuntu-24.04`, JDK 17) | 0.725 ms | 0.125 ms |

The 31 December 2026 run for commit `f1ac705` additionally timed the six largest ground/water recipes at the normal 128-pixel bucket. Each time is one rasterization on the CI runner (not a phone measurement and not a before/after comparison):

| Recipe | Android core JVM | Desktop Linux GCC | Desktop Windows MSVC |
|---|---:|---:|---:|
| sand | 481.400 ms | 229.668 ms | 223.258 ms |
| road | 408.812 ms | 249.355 ms | 265.824 ms |
| grass_b | 334.615 ms | 182.706 ms | 184.053 ms |
| grass_d | 299.848 ms | 181.954 ms | 182.012 ms |
| grass_f | 284.404 ms | 180.454 ms | 179.993 ms |
| water | 307.220 ms | 195.450 ms | 186.192 ms |

These values expose the cost of the large recipes but are machine- and runner-dependent. They do not establish an Android device frame-time improvement; a comparable device trace is still required.

A chunk is generated in under a millisecond and a tick takes a hundredth of a millisecond on the desktop and a tenth on the JVM: the
simulation is far from the frame budget. What a phone spends goes to drawing, which only the phone can say.

The 31 December run (`ci-desktop`, commit `1afe78a`) reported combat setup at 60.972 ms (Windows) and 22.219 ms (Linux). Indexed/scan pack loading was 14.924/280.144 ms (Windows) and 9.342/107.537 ms (Linux). Structured/string cache-key lookup medians were 10.176/18.555 ms (Windows) and 5.456/9.070 ms (Linux). These are host/CI measurements, not frame-rate claims for a physical Android device.

The 29 December run is the baseline after the shared Android/desktop loading and frame-pipeline changes in PR #298. The same CI
jobs reported combat setup at 57.221 ms (Windows), 22.595 ms (Linux), and 31.749 ms (Android JVM). Indexed/scan pack loading was
14.808/259.798 ms (Windows), 9.886/110.047 ms (Linux), and 6.151/91.838 ms (Android JVM). The cache-key lookup medians were
10.501/19.511 ms (Windows), 5.650/9.077 ms (Linux), and 6.860/15.452 ms (Android JVM), structured/string respectively. These
are host/CI measurements, not frame-rate claims for a physical Android device.

The test on the emulator of that pull request passed on API 30 and API 34 (one test, none failed).

The textures of all the art of the base pack at the largest bucket of each level: about 12 MiB at 64 (low), 49 MiB at 128 (normal) and
196 MiB at 256 (high), counted by the same tests (Android keeps a copy of every picture on the CPU, so up to twice that).

### Pack loading comparison

Final same-run comparison, five-load medians from pull request #290 on 28 December 2026:

| Client | Indexed | Legacy scan | Scan / indexed |
|---|---:|---:|---:|
| Desktop, Windows MSVC | 20.524 ms | 403.961 ms | 19.7× |
| Desktop, Linux GCC | 9.960 ms | 108.981 ms | 10.9× |
| Android core on the JVM (Ubuntu 24.04, JDK 17) | 6.119 ms | 78.638 ms | 12.9× |

Both paths loaded the same document IDs. The index cut measured pack loading by 91–95% on these CI runners. These are comparisons
inside CI, not Android phone frame times.

## On the emulator, every night

`.github/workflows/nightly.yml` runs the game on an Android emulator of API 30 and of API 34 (`android/app/src/androidTest/.../LifecycleTest.kt`):
it starts and draws, turns to landscape and back to portrait, goes to the background (the surface and the context may be lost) and comes
back, and it is still the same game: neither the activity nor the game is created again, and the textures are managed. It runs every night
on `main`, by hand (`gh workflow run nightly.yml`), and on a pull request that changes the workflow or the test. The emulator draws with
a software renderer: its frame times say nothing about a phone.

**The lost context.** The textures of the art (`game/TextureCache.kt`) and of the font (`game/PackFont.kt`) are managed textures of
libGDX made from pixmaps that are kept: when Android takes the OpenGL context away (a pause, a long time in the background), libGDX
loads every one of them again by itself. Before this, they were plain textures, and a lost context left them empty.

## On the owner's phone

The CI cannot measure a phone. The owner records field measurements here. The release checklist still asks for separate
FPS readings in three named scenes: the start in Fenwick, a village of the world and a fight with many creatures. The two diagnostic
archives received on 2 January 2027 provide a useful device-wide baseline, but their logs do not identify the location or activity;
they must not be assigned to those three scenes.

### Android field traces — 2 January 2027

Both archives are from game version 0.0.1, the same Android 15 device (kernel `6.6.118-android15-8-g0908354dac1b-ab16143355-4k`, density 3.25, Java heap limit 256 MiB, save slot 1). The marketed device model was not included in `device.txt`. Values below summarize five-second diagnostic windows; FPS is the reported window statistic, not a claim about every frame.

| Profile | Local capture window (Europe/Rome) | Resolution | Windows | FPS min / median / max | Largest frame reported in a window | Frames over 33 ms in one window | Chunks | Peak Java heap | Peak estimated texture memory | Max CPU raster job | Queue rejections | Failed jobs |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Portrait, high | 05:10:27–05:13:30 | 1280×2772 | 55 | 115 / 121 / 122 | 126.01 ms | 1 | 25–36 | 184 / 256 MiB | 98.7 MiB | 8757.86 ms | 48 | 0 |
| Landscape, normal | 05:06:44–05:09:17 | 2772×1280 | 58 | 110 / 120.5 / 122 | 99.30 ms | 1 | 25–36 | 158 / 256 MiB | 29.1 MiB | 2186.40 ms | 26 | 0 |

The frame summaries show stable reported throughput across these captures (median 121 FPS in portrait/high and 120.5 FPS in landscape/normal); the logs do not show sustained windows with repeated frames above 33 ms. The isolated maximum-frame values are retained rather than hidden by the median. No texture bake failed. Queue rejections mean the eight-job outstanding-work limit was reached and a request was deferred; they are not failed jobs.

The high-quality 256-pixel bucket is the clear resource hotspot: individual CPU raster jobs for large ground/water recipes (including `grass_e` and `water`) reached 8.76 s in this capture, compared with 2.19 s at normal quality. This is rasterization on the bounded background workers, not an OpenGL upload or a frame-time measurement. The current pipeline already limits outstanding jobs to eight and performs GL uploads on the render thread with a per-frame budget. These traces therefore support keeping the current safe pipeline and investigating recipe-level CPU cost with a reproducible benchmark before changing the raster algorithm or image quality. They do not prove that the same frame rate will hold in every scene or on every device.


## Diagnostic logs

Both clients write a private local `diagnostics.log` beside their save data. Writes are asynchronous, capped at 2 MiB, and rotate to
`diagnostics.previous.log`; no log data is uploaded. Android emits startup and world-load timings plus five-second summaries of frame, update, world scene, atmosphere, lights,
ambience, interface and simulation-tick time, slow frames, loaded chunks and enemy count; texture summaries split document parsing,
CPU rasterization and render-thread uploads, and identify the slowest raster recipe in each window. Memory summaries report Java heap
use. Desktop emits the same frame-stage and texture summaries plus individual frames over 100 ms. The existing `crash.txt` remains the crash report; it is separate from the performance
trace.

To capture a useful trace, start the game, load a save, reproduce one stall or slow area for at least 30 seconds, then export:

- **Android:** open Options and use **Share diagnostic logs**. Choose a mail, drive, or file app in the system share sheet and save or
  send `aethermoor-diagnostics.zip`.
- **Desktop:** press **F9**. The `exports/aethermoor-diagnostics` folder opens with the logs and `device.txt`; zip that folder if you want
  to attach one file.

The package has the log files and technical context (version, platform, resolution, quality, slot on Android). It excludes game saves.
Attach it here and tell me what action caused the stall. Diagnostics contain timings and counts, not player names or save data.

| Date | Phone | Android | Quality | Fenwick | A village | A big fight |
|---|---|---|---|---|---|---|
| 2 January 2027 (aggregate portrait trace; location not tagged) | model not reported | Android 15 | high | not attributable from log | not attributable from log | not attributable from log |
| 2 January 2027 (aggregate landscape trace; location not tagged) | model not reported | Android 15 | normal | not attributable from log | not attributable from log | not attributable from log |
