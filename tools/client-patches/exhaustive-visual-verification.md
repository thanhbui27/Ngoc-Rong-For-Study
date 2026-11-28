# Catalog verification — 2026-11-28

The V33–V37 fixes passed the equipment and native-render checks below. This
does not mean that every catalog entry is usable: 51 entries remain blocked.

| Category | Rendered | Blocked |
| --- | ---: | ---: |
| Costumes | 980 | 30 |
| Mounts | 26 | 0 |
| Back accessories | 122 | 7 |
| Mini pets | 118 | 0 |
| Titles | 10 | 1 |
| Follow pets | 4 | 12 |
| Ordinary equipment | 209 | 1 |
| Total | 1469 | 51 |

Full per-item results, including the blocked IDs/names, are in
[exhaustive-visual-verification.json](exhaustive-visual-verification.json).

## What was checked

- 1520 named visual/equipment items: 4560 attempts through the actual BE equip
  validator on three races, including appearance getters and previously saved
  rejected clothing. Isolated JVM; no production inventory/database writes.
- 1469 ready items rendered through the native Unity client over at least 96
  cycles per item, both orientations. Costumes exercised all 33 native poses;
  mini pets exercised the normal movement poses used by the pet renderer.
- 2203 named inventory templates compared to downloaded native metadata.
- 13288 referenced icon IDs checked against the native download cache. The 19
  missing source IDs belong to blocked entries; no unexpected missing/hash errors.
- 53212 existing referenced PNGs at x1–x4 decoded successfully, including named
  mount layers. Deliberate transparent padding is allowed.
- A final 136-item native regression covered all mini pets, the seven generated
  dwarf accessories, recovered costume art, both blue fusion costumes and mount
  897. All passed. Each dwarf selected all four walking frames: 4, 5, 6, 7.
- 20 related Java unit tests, five clone auto-link tests and 56 Unity animation
  selector/state checks passed.

These are independent native previews and BE validation, not a live purchase/use
of every item. The test account finished at Kame beside Thần Mèo admin with its
original equipment. Technical checks and reference comparisons do not guarantee
that every art/design choice is correct.

## Repairs found during this run

- Rejected placeholder costume art and malformed clothing; kept safe appearance
  fallbacks for already saved invalid equipment.
- Fixed 13 missing/wrong inventory icon references and published 36 existing
  source icons at all four zooms.
- Replaced five negative image sentinels in parts 2098/2118 with transparent
  layer 2955, and normalized future negative part-image IDs at load time.
- Restored native mini-pet layer order: rear wings no longer hide a full pet
  body, and jump/fall poses omit a redundant head.
- Repaired 14 missing/empty low-zoom files and 112 placeholder zoom files from
  intact artwork with the exact same image IDs at another zoom. The latter set
  contains 111 visible recoveries and one equivalent single-pixel layer.
- Fixed the legacy bag-frame reset that froze seven dwarf walking animations.
- Costumes 1869/2662 retained their own blue fusion head and now use matching
  blue fusion body/legs instead of golden Piccolo art. The clone reference and
  existing local clone preview mapping were corrected as well.

## Deployment and reproducibility

Runtime/resource revision: `9d5c06d6c686b594d1ac17eaa4eef04134c40f43`.
[Production deployment](https://github.com/thanhbui27/Ngoc-Rong-For-Study/actions/runs/46162710993)
completed successfully without Docker. SQL is at V37; data/item versions are
38/36. Every V33–V37 SQL migration was rehearsed twice on temporary table copies;
live snapshots confirmed only the intended rows changed. Deployment reported
no pending migrations and restarted services successfully.

The local Unity sources already include the client patches. Previously built
player executables still require a rebuild for the client-side layer/action fixes.
No new distributed player binary was built by this verification task.

Re-run tools from the repository root:

1. Export the catalog read-only and create a plan with
   `tools/part-editor/prepare_exhaustive_visual_test.py`.
2. Run `ExhaustiveVisualEquipmentCheck.java` against freshly compiled BE classes,
   then run the optional Unity harness as documented in the README.
3. Decode all zooms with `tools/part-editor/verify_exhaustive_visual_assets.py`.
4. Merge full and explicitly selected post-fix native results with
   `tools/part-editor/summarize_exhaustive_visual_check.py`. This fails on remaining
   unexpected native/equip/image errors or insufficient native draw cycles.

The tools compare the tested committed PNG revision, excluding unrelated dirty
working-tree assets. Unnamed reserved item-template positions are outside scope.
