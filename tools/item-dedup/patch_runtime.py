"""Apply the same small compatibility changes to local and deployed sources.

Exact byte replacements keep unrelated working-tree changes intact. Idempotent.
"""
from pathlib import Path
import re
import sys


def inventory_comparisons(data):
    data = re.sub(rb"ItemIdAliases\.same\((\w+\.template\.id), (\w+)\)\.template\.id",
                  rb"ItemIdAliases.same(\1, \2.template.id)", data)
    return re.sub(rb"(\b\w+\.template\.id) == (\w+(?:\.\w+)*)",
                  rb"nro.models.item.ItemIdAliases.same(\1, \2)", data)


def patch(root):
    changes = {
        "server/Manager.java": [
            ("// load item template\n", "// load item template\n            nro.models.item.ItemIdAliases.load(con);\n"),
        ],
        "services/ItemService.java": [
            ("return Manager.ITEM_TEMPLATES.get(id);", "return Manager.ITEM_TEMPLATES.get(nro.models.item.ItemIdAliases.resolve(id));"),
        ],
        "services/InventoryService.java": [
            ("list.get(i).template.id == tempId", "nro.models.item.ItemIdAliases.same(list.get(i).template.id, tempId)"),
        ],
        "models/player/NPoint.java": [
            ("int tempID = item.template.id;", "int tempID = nro.models.item.ItemIdAliases.behaviorId(item.template.id);"),
            ("int tempID = itemsBody.get(5).getId();", "int tempID = nro.models.item.ItemIdAliases.behaviorId(itemsBody.get(5).getId());"),
        ],
        "models/player/SetClothes.java": [
            ("switch (ct.template.id)", "switch (nro.models.item.ItemIdAliases.behaviorId(ct.template.id))"),
            ("this.ctHaiTac = ct.template.id;", "this.ctHaiTac = nro.models.item.ItemIdAliases.behaviorId(ct.template.id);"),
        ],
        "models/player/EffectSkin.java": [
            ("ct.template.id >= 618 && ct.template.id <= 626", "nro.models.item.ItemIdAliases.behaviorId(ct.template.id) >= 618 && nro.models.item.ItemIdAliases.behaviorId(ct.template.id) <= 626"),
        ],
    }
    for relative, replacements in changes.items():
        path = root / "Server/src/main/java/nro" / relative
        data = path.read_bytes()
        newline = b"\r\n" if b"\r\n" in data else b"\n"
        for old, new in replacements:
            old, new = old.encode().replace(b"\n", newline), new.encode().replace(b"\n", newline)
            if new in data:
                continue
            if data.count(old) != 1:
                raise ValueError("Unexpected source in " + relative)
            data = data.replace(old, new)
        path.write_bytes(data)
    # Item comparisons/searches and item-ID switches must accept both identities.
    # Option IDs, wire payload IDs and persisted IDs are intentionally untouched.
    for relative in ("services/InventoryService.java", "services/ItemService.java", "services/func/UseItem.java", "models/player/EffectSkin.java"):
        path = root / "Server/src/main/java/nro" / relative
        data = path.read_bytes()
        data = re.sub(rb"switch \((\w+\.template\.id)\)", rb"switch (nro.models.item.ItemIdAliases.behaviorId(\1))", data)
        if relative == "services/InventoryService.java":
            data = inventory_comparisons(data)
        path.write_bytes(data)


if __name__ == "__main__":
    patch(Path(sys.argv[1]).resolve())
