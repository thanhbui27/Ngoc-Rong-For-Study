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
