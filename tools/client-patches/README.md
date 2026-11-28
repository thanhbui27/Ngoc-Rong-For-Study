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


## Wearable titles and back effects (V30)

Apply `wearable-titles.patch` after `reset-item-preview.patch`. This is also
applied directly to the local Unity project. `Controller2.readInfoEffChar` already
handles command -128; the primary controller must not consume it again.
The backend sends one 12-byte add payload and a targeted 7-byte remove payload.
Removing a title no longer clears all character effects. Back-accessory changes
remove only the previous bag effect, preserving titles in the 201â€“254 ID range.

The Unity project is outside this repository; an existing distributed player
build requires a rebuild from these patched sources.


## Full-body mount and back animation (V32)

Apply `full-body-animation.patch` to `Assets/Scripts/Char.cs` after the earlier
preview/title patches, and copy `FullBodyAnimation.cs` to `Assets/Scripts`.
Copy `FullBodyAnimationCheck.cs` to `Assets/Editor` for the optional 50-case check.
These files are already applied to the local NroHihi checkout.

Mount parts 11â€“16 now use 12-pose, two-layer atlases: takeoff 0â€“3, flight 4â€“7,
landing 8â€“11. Phase elapsed time resets when the mount state changes; the last
launch/landing pose is held rather than looping. Other mounts keep their original
frame logic. The 7 full-body dwarves on bag IDs 125â€“131 choose idle gestures while
standing, walk frames while running and a tucked pose while jumping/falling.

An existing distributed client still displays the 12-pose atlas as a single loop.
Rebuild from the patched Unity source to enable the separate action states.
Staff/ball mount anchors align the shaft/top surface with the rider's feet.
Raw drawings and the actual built-in image_gen prompts are retained under
`tools/part-editor/artwork/full-animation`; export them with
`import_full_animation_art.py --snapshot PRE_V32_EXPORT`.
