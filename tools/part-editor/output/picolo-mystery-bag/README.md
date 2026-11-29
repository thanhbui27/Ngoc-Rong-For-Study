# Túi Mù Picolo resource

The approved Picolo mystery-box concept is preserved as `concept-approved.png`.
It was created with the built-in ImageGen tool; the exact generation prompt is
in `generation-prompt.txt`. Resource preparation only removes transparent
margins and resizes with nearest-neighbor sampling, preserving the design and
alpha. The generated source in the user's ImageGen library is left intact.

Installed **icon ID 32695** (not an item-template ID):

| Zoom | PNG | Dimensions |
| --- | --- | --- |
| x1 | `Server/resources/normal/image/1/icon/32695.png` | 24 × 24 |
| x2 | `Server/resources/normal/image/2/icon/32695.png` | 48 × 48 |
| x3 | `Server/resources/normal/image/3/icon/32695.png` | 72 × 72 |
| x4 | `Server/resources/normal/image/4/icon/32695.png` | 96 × 96 |

This follows the existing mystery boxes' logical 24-pixel size. The ID was
absent from all four resource folders, the captured JSON catalog and the
reviewed DBeaver item metadata. It follows the existing highest icon ID 32694
and remains below the client's signed-short limit. All PNGs are RGBA with
transparent margins. File hashes and crop bounds are in
`installed-image-ids.json`. The resource loader discovers these files by ID.

`../../install-picolo-mystery-bag-icon.ps1` reproduces the conversion and refuses
to overwrite installed icons. No template/shop/reward row is created by this
image import; the separate bag definition can reference `icon_id = 32695`.

## Picolo / Namec costume candidates

IDs in the first column are the target IDs from the captured
`Server/resources/reference/server14/item-templates.json`. The previous-DB
column comes from the metadata exported read-only through DBeaver on
2026-11-29, before V40. It is a historical lookup, not a fresh live query.
Every candidate below has all three head/body/leg mapping IDs in that metadata
and a bundled icon at every zoom. Their appearance has not been retested in a
running game as part of this image import.

| JSON ID | Previous DB ID | Name | Wearable by | Icon |
| --- | --- | --- | --- | --- |
| 1829 | 2650 | Cải trang Pôcôlô (white turban) | All genders | 15232 |
| 877 | 2371 | Cải trang Pocolo (sunglasses) | Namec | 7926 |
| 907 | 2386 | Cải trang Siêu thần Namếc | Namec | 8315 |
| 1867 | 2661 | Cải trang Super Pôcôlô (gold/orange) | All genders | 15611 |
| 939 | 2404 | Cải trang Pôcôlô thời trang | Namec | 8724 |
| 958 | 2418 | Cải trang Pôcôlô võ sĩ | Namec | 9001 |
| 1499 | 2543 | Cải trang Pôcôlô Dragon | Namec | 12657 |
| 1926 | 2683 | Cải trang Ác Ma Pico | All genders | 16172 |
| 2033 | 2721 | Cải trang chú hề Picolo | All genders | 17121 |
| 973 | 2426 | Số 10 Pôcôlô | All genders | 9207 |
| 1379 | 2511 | Cải trang Thầy giáo Pô cô lô | Namec | 11946 |
| 923 | 2399 | Cải trang Pico Noel | Namec | 8545 |
| 1157 | 2466 | Noel Pôcôlô | Namec | 10780 |

`namec-costumes.json` preserves the descriptions, gender flags and existing
appearance mappings; `namec-costumes.csv` is the compact selection table.
Special effects described by templates must be checked against active gameplay
code separately before adding them to the proposed stat budget.
