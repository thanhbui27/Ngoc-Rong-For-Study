# Unity item preview fix

Applied locally to `D:/Code/game nro/NroHihi/Assets/Scripts/Char.cs`.
The client is outside this Git repository, so `reset-item-preview.patch` carries
the Char/Controller changes for other Unity checkouts. Apply from the Unity project root using
`git apply /path/to/reset-item-preview.patch` (or apply the diff manually).

Each preview starts from the captured equipped appearance. Missing slots restore
that base, including an empty bag (`-1`), and closing the panel restores every slot.
This prevents a partial/unconfigured item from inheriting the previous preview.

Copy `ItemPreviewRegressionCheck.cs` into `Assets/Editor` and select **Tools / NRO / Check item preview isolation**. The result is
written to `%TEMP%/nro-item-identity/preview-regression.json`. All five passed in Unity
2022.3.62f2 on 2026-11-28. The editor helper is not included in player builds.


## Skill shortcut persistence

### Capsule / NPC sparring audit (2026-12-02)

The client intentionally rejects ordinary mob targets in PK modes 3 and 4
(`Char.isAttacPlayerStatus`, `GameScr.isMeCanAttackMob`). NPC training bosses,
including Tàu 77 and Karin, set mode 3 without registering a PVP session.
The server now clears that mode when the player exits an offline training map,
including capsule travel. Other PK modes and ordinary-map PVP are preserved.
The new server regression failed with mode 3 before the fix and passes after it.
No Unity project or Player build was started for this check.

`python tools/client-patches/test_skill_switch.py` now checks 54 assertions using
the real client methods: mana costs, rejected DCTT followed by punch/beam,
selection on the first click, charging locks, and mob targeting before/after PK
cleanup. This compiles only a standalone test harness, not the game client.

The follow-up review below fixes charge flags surviving map travel and extends
the regressions to cover actual map-reset code and mixed direct/shortcut casts.

The isolated server persistence check
`PlayerSaveRegressionTest.disconnectAfterLeavingKarinPersistsVegetaAndLatestCharacterData`
uses the actual map transfer, logout cleanup, save service and serializer against
H2. It saves map 19 and the latest position/money after leaving map 46. It does
not reproduce or resolve the user's live report of being returned to Karin
after closing the Player window. A socket EOF warning containing the last packet
ID `-29` is not evidence of a malformed login packet.

## Follow-up: skill selection and map arrival (2026-12-02)

`map-session-lifecycle.patch` is applied to the local Unity sources. Apply it
**after** `skill-mana-switch.patch` on other checkouts. It includes five files:
Controller, GameScr, Main, Session_ME and Session_ME2. The Unity project is outside
this repository; the patch preserves its changes in Git.

Map arrival uses the existing `stopUseChargeSkill` to cancel the old charge and
clears old projectiles, attack targets/effects, queued arrival commands and local
teleport state. It keeps skill choice, cooldown, MP, transformations and active
freeze effects. A frozen character retains its movement lock.

Direct/panel casts can change `myskill` while leaving `lastSkill` on an older
selection. Returning to that older skill now sends its selection to the server
before attacking. Repeated casts of the current skill keep the existing behavior.

`python tools/client-patches/test_skill_switch.py` passes 54 assertions using
extracted real selection, MP validation, charge cancellation and map-reset code.
The baseline reproduces stale charge locks and a skipped selection after a direct
beam cast. This is an isolated source-level regression, not a Unity gameplay run.

## Follow-up: disconnect and persistence

The server now serializes incoming actions with final logout using the existing
session lock. An accepted map action finishes before logout can save or dispose
its character. Partial packets are rejected with `readFully`, instead of applying
a zero-filled remainder to a movement, capsule selection or other action.

Before removing a character from a map, `exitMap` records that actual map for
saves during the leave/join interval. Map references are visible across threads;
the serializer reads one reference rather than dereferencing a field twice while
another thread can clear it. The existing save transaction/retry logic remains.

Client quit flushes queued final actions for a short grace period before closing
the socket (250 ms loop budget and write timeout). This is best effort when a
connection is broken or the OS forcibly kills the process. Server saving still
owns character persistence and does not require a new client save packet.

The SQL regressions include both the transfer/logout path and a real loopback
socket EOF after Karin (46) to Vegeta (19), using the real collector, cleanup,
transaction and serializer with an isolated H2 database. They verify Vegeta,
latest position/money and account logout. A separate deterministic regression
proves logout waits for an in-flight map action; another proves partial commands
are never dispatched. These reproduce concrete failure mechanisms, not the exact
intermittent incident in the user's running Player/VPS.

## Follow-up: other client/network checks

Both client transports synchronize outgoing queue/cipher ownership, reserve a
connection before spawning a worker, and isolate each receiver's stream/key.
Old workers cannot deliver messages or close a new connection. Close discards old
queues; remote EOF preserves the final server reply until dispatch or reconnect.
Dispatch dequeues before invoking handlers, so exceptions/reconnects cannot
replay a message or remove the next connection's first message. Socket failures
terminate the broken transport rather than silently dropping encrypted actions.
Final frames are buffered and written together, and worker threads are background
threads. Main's pause callback also handles an already-cleared keyboard safely.

The server outgoing queue uses `ConcurrentLinkedQueue`; a failed socket write
closes its transport so the collector can trigger the existing final-save path.
No connection-wide writer/session lock inversion was added.

Validation:

- `python tools/client-patches/test_network_lifecycle.py`: 80 assertions on each
  transport; 12,800 encrypted select/attack frames plus quit-flush/reply frames,
  concurrent producers, repeated reconnect, a delayed stale collector, write
  failure and handler exceptions. Only loopback sockets are used. The baseline
  fails because outgoing actions survive close.
- Full server `mvn test`: 694 tests, 690 passed, 4 skipped, no failures/errors.
  Three skips require opt-in MySQL integration; one requires external catalog
  metadata. No persistent development database or Docker services were used.
- The full C# client assembly compiles against the existing Unity 2022.3.62f2
  references with no compile errors; existing project warnings remain.
- The patch was applied to baseline copies and matched all five current files.

Evidence summary: `map-session-lifecycle-verification.json`. Backups and detailed
local logs are in `D:/Code/game nro/.codex-backups/client-lifecycle-review-20261202`.
The initial source review did not rebuild a distributed Player or verify live
gameplay/VPS behavior. See the follow-up build below. The updated client and server
are required to receive both sides of the fix. Review coverage focused on skills,
map/capsule transition, network lifecycle, quit/pause and persistence; it is not a
claim that every client feature is bug-free.

### Windows Player rebuild and tests (2026-12-02)

The existing `ReferenceLiveAuditBootstrap.BuildWindows` successfully rebuilt
`D:/Code/game nro/NroHihi/build/Nro Bun.exe` with Windows x64 IL2CPP and obfuscation
kept enabled. The native GameAssembly and metadata were regenerated. The batch
Editor exited with return code 0. The initially open Editor and old Player were
closed normally before building, so only one build owned the project.

Revalidation passed 54 skill assertions and 80 network assertions per transport
(160 total). `SkillShortcutRegressionCheck.Run` then passed all 122 assertions
inside Unity itself; that batch Editor also exited successfully. No extra Docker
services or databases were provisioned.

The new Player launched and reached the TEST server. Its saved test account was
rejected twice with “Đăng nhập thất bại, vui lòng đăng nhập lại!”; the preceding
`build-skill-mana-fix` Player was tried separately and received the same rejection.
The local Login source maps this message to the duplicate-session branch, but the
running server's state/version was not inspected. Live casts, capsule travel and
re-login position persistence therefore remain **unverified**, rather than passed.

Both Players, both batch Editors, the native compiler processes and Unity Hub
were closed after testing. Detailed build/test logs and artifact SHA-256 hashes
are in `D:/Code/game nro/.codex-backups/client-lifecycle-build-20261202`.
The test account's saved credentials were not modified.

## Earlier shortcut persistence fix

Apply `skill-shortcut-persistence.patch` from the Unity project root. It is
already applied to the local NroHihi project. Keyboard assignments in all ten
slots now send the existing `-113` save request, just like touch assignments.
The server retains the shared keyboard/touch layout through its existing player
save and restores it at login. Rebuild the distributed client to apply this fix.

Copy `SkillShortcutRegressionCheck.cs` to `Assets/Editor` and run **Tools / NRO /
Check skill shortcut persistence**. It captures outgoing save packets, verifies
all ten keyboard slots, and restores both bars from the saved server payload,
without connecting to a server or changing a real character.
The Unity check passed all 122 assertions on 2026-12-02. The Windows player
build was stopped at the user's request; the running PC build still needs
rebuilding before keyboard assignments will persist.

Migration V65 separately aligns all seven levels of the TDHS, energy recharge,
and Spirit Bomb books in Uron's shop with their learned skill icons. It reuses
existing images and advances the item cache version; no client rebuild is
needed for the shop icons.


## DCTT interrupting a rejected map transfer (2026-12-05)

`dctt-map-reset.patch` is applied after `dctt-revival-state.patch` in the local
Unity project. A rejected map transfer (command 46) now releases `ischangingMap`
as soon as its reply arrives. Previously, a reset to a different height waited
for animation state 16 to finish before releasing that flag. A DCTT position
reply (123), or death followed by revival, could interrupt that animation and
leave movement packets permanently suppressed while the character moved locally.
The next authoritative position then pulled the character back.

Waypoint detection skips state 16, including the air-map boundary, so releasing
the request flag does not immediately retry the rejected transfer during its
reset animation. Ordinary DCTT replies still preserve an actual pending map
transfer's movement gate.

`python tools/client-patches/test_dctt_revival.py` reproduces the interrupted-reset
failure on the previous source and passes on the patched source. It uses the
actual reset, position-update, waypoint and movement-send methods, covering DCTT,
death/revival, both waypoint paths, normal/same-height resets and a still-pending
map transfer. `test_skill_switch.py` also passes all 54 assertions. These are
isolated regressions; the user's exact live packet sequence was not captured.
The client must be rebuilt; deploying the server alone cannot apply this fix.

The existing Windows x64 IL2CPP build at `NroHihi/build/Nro Bun.exe` was rebuilt
successfully on 2026-12-05 with obfuscation enabled. The batch Editor exited with
code 0; the managed build input contains all three updated methods, and native
GameAssembly/metadata were regenerated. The prior build, source backup, build log
and new artifact hashes are retained outside this repository in
`D:/Code/game nro/.codex-backups/dctt-map-reset-20261205`. Live gameplay remains
unverified; no live account or VPS was accessed for this change.

## DCTT across death and revival (2026-12-04)

`dctt-revival-state.patch` is applied after `dctt-rejection-recovery.patch` in
the local Unity project. Death, revival and incoming map data now clear pending
position updates, old skill animations, queued movement actions and teleport
movement locks. A position/skill update cannot restart a dead local character.
The normal server-confirmed teleport path remains available after revival.

`python tools/client-patches/test_dctt_revival.py` exercises the actual client
methods for death during a cast, late position messages, revival, subsequent
teleports and map cleanup. The existing skill-switch check also covers the
modified cast guard. These client changes require a rebuilt executable.

## Rejected DCTT recovery (2026-12-04)

`dctt-rejection-recovery.patch` is applied to the local Unity client. DCTT no
longer moves the local character or sets the movement-send lock before the
server accepts the cast. Existing command 123 supplies the accepted position.
The server also sends that command with the unchanged authoritative position
when DCTT is rejected, allowing older clients to recover from their prediction.
Range, mana and cooldown validation still apply. The client change requires
a rebuilt executable; the rejection recovery is available after server deploy.

## Bà Hạt Mít first-open investigation (2026-12-04)

`bhm-menu-timing.patch` is applied to the local Unity sources. It logs elapsed
time for menu layout and popup text layout only for NPC 21 (Bà Hạt Mít), using
Stopwatch and Unity Debug.Log. Reproduce the first crystal-function selection
after restarting a rebuilt client and compare `BHM menu layout` and
`BHM popup layout` against subsequent selections. These are diagnostic changes;
the first-open freeze has not been reproduced or confirmed fixed locally.
The running executable predates this patch and must be rebuilt to collect data.

## Direct combine menus (2026-12-04)

`direct-combine-menu.patch` is applied to the local Unity client. The shared
combine button now sends its preview request once and displays the server's
choices directly. It no longer opens the single-option "Thường" menu, whose
button sent the same request a second time. This covers all combine panels,
including equipment, earrings, crystal stars, books and dragon-ball fusion.
The unused menu builder and resend action have been removed.

The server also opens crystal-star drilling directly from Bà Hạt Mít instead
of asking "Bằng ngọc" first. Bunma, Dende and Appule open their shops directly;
existing quest, race and Namek-dragon branches still take priority.
Cost confirmations and menus with distinct choices remain in place.

The Unity project is outside this repository. Rebuild the client from the
patched sources to remove "Thường" in an existing executable; deploying the
server alone cannot update that client menu.

## Switching skills after a rejected mana cost

`skill-mana-switch.patch` is applied to the local Unity client. Switching from
DCTT to an affordable punch or beam now continues into the existing attack
path on the same click. The old switch-only return required another click and
prevented attacks while alternating skills. The final animation-start guard
also checks available MP for every skill before cooldown, MP, teleport, or
animation state changes; it previously guarded only transformation.

Run `python tools/client-patches/test_skill_switch.py` to exercise the actual
selection methods and final rejection guard without Unity. The 24 assertions
cover DCTT/punch/beam switching, rejected casts, percent/all-MP costs and the
existing charging lock. The pre-fix source reproduces the switch-only failure.
Compile checks against Unity 2022.3.62f2 references also passed. The Windows
IL2CPP build succeeded on 2026-12-02 at `NroHihi/build-skill-mana-fix/Nro Bun.exe`.
The old failure was observed in the running client; on the rebuilt client the
user confirmed DCTT with insufficient KI followed by beam/punch attacks works
normally. Rebuild other distributed Players to apply this client-only fix.

## Beebyte build callback compatibility

`beebyte-build-callbacks.patch` is applied to the local Unity client. For Unity
2018.2 and newer, obfuscation now runs from the player-DLL callback before
success validation, including script-only builds. The legacy scene hook is
retained only for older versions, preventing a second obfuscation pass.
Script assembly paths come from the build report, preserving Editor assemblies.
Obfuscator errors still fail the build, and compiled-plugin restoration runs
even when obfuscation throws. Obfuscation remains enabled.

Validated on 2026-12-02 by compiling against Unity 2022.3.62f2 references and
16 offline callback assertions; the unpatched hook reproduced the reported
failure. A full Player build was not rerun, following the user's request to
avoid launching Unity. Callback API reference:
https://docs.unity3d.com/2022.3/Documentation/ScriptReference/Build.IPostBuildPlayerScriptDLLs.OnPostBuildPlayerScriptDLLs.html

## Wearable titles and back effects (V30)

Apply `wearable-titles.patch` after `reset-item-preview.patch`. This is also
applied directly to the local Unity project. `Controller2.readInfoEffChar` already
handles command -128; the primary controller must not consume it again.
The backend sends one 12-byte add payload and a targeted 7-byte remove payload.
Removing a title no longer clears all character effects. Back-accessory changes
remove only the previous bag effect, preserving titles in the 201–254 ID range.

The Unity project is outside this repository; an existing distributed player
build requires a rebuild from these patched sources.


## Full-body mount and back animation (V32)

Apply `full-body-animation.patch` to `Assets/Scripts/Char.cs` after the earlier
preview/title patches, and copy `FullBodyAnimation.cs` to `Assets/Scripts`.
Copy `FullBodyAnimationCheck.cs` to `Assets/Editor` for the optional 56-case check.
These files are already applied to the local NroHihi checkout.

Mount parts 11–16 now use 12-pose, two-layer atlases: takeoff 0–3, flight 4–7,
landing 8–11. Phase elapsed time resets when the mount state changes; the last
launch/landing pose is held rather than looping. Other mounts keep their original
frame logic. The 7 full-body dwarves on bag IDs 125–131 choose idle gestures while
standing, walk frames while running and a tucked pose while jumping/falling.

An existing distributed client still displays the 12-pose atlas as a single loop.
Rebuild from the patched Unity source to enable the separate action states.
Staff/ball mount anchors align the shaft/top surface with the rider's feet.
Raw drawings and the actual built-in image_gen prompts are retained under
`tools/part-editor/artwork/full-animation`; export them with
`import_full_animation_art.py --snapshot PRE_V32_EXPORT`.


## Exhaustive catalog verification (V33–V37)

Apply `mini-pet-layering.patch` after `full-body-animation.patch`. It keeps rear
wings/halos behind a full pet body and omits redundant heads for jump/fall poses.
The full-body patch also prevents legacy two-frame bag logic from resetting the
seven dwarves' walking animation counter.

`ExhaustiveVisualCatalogCheck.cs` is an optional editor-only harness, not player
code. Apply `exhaustive-catalog-hook.patch` to Main.cs, copy the harness to
Assets/Editor, then put the JSON generated by
`tools/part-editor/prepare_exhaustive_visual_test.py` at
`%TEMP%/nro-exhaustive-visuals/plan.json`. Provide a one-use `login.json` there
with username/password fields for the explicitly authorized game test account.
The harness deletes it immediately after login and never writes credentials to
source, screenshots or reports. It draws separate Char objects with the native
renderer, checks downloaded image hashes/metadata, iterates poses and both
orientations, and validates restoration without changing the real inventory.

This renderer check is paired with `ExhaustiveVisualEquipmentCheck.java`, which
calls actual BE equipment validation for every item on all three races in an
isolated JVM, without starting the server or writing to a database. The final
per-item report records blocked items separately from successful native renders;
it is not a claim that every catalog item was bought on a live account.

The completed run and remaining blocked IDs are recorded in
`exhaustive-visual-verification.md` and `exhaustive-visual-verification.json`.
