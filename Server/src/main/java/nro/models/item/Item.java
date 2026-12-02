package nro.models.item;

import nro.consts.ConstItem;

import java.util.ArrayList;
import java.util.List;

public class Item {

    private static final ItemOption OPTION_NULL = new ItemOption(73, 0);

    public ItemTemplate template;

    public String info;

    public String content;

    public int quantity;

    public List<ItemOption> itemOptions;

    public long createTime;

    public boolean isNotNullItem() {
        return this.template != null;
    }

    public Item() {
        this.itemOptions = new ArrayList<>();
        this.createTime = System.currentTimeMillis();
    }

    public String getInfo() {
        String strInfo = "";
        for (ItemOption itemOption : itemOptions) {
            if (itemOption.optionTemplate.id >= ConstItem.OPTION_VIEN_O_10
                    && itemOption.optionTemplate.id <= ConstItem.OPTION_CHI_MANG_KHAM) continue;
            strInfo += itemOption.getOptionString();
        }
        return strInfo;
    }

    public String getInfoItem() {
        String strInfo = "|1|" + template.name + "\n|0|";
        for (ItemOption itemOption : itemOptions) {
            if (itemOption.optionTemplate.id >= ConstItem.OPTION_VIEN_O_10
                    && itemOption.optionTemplate.id <= ConstItem.OPTION_CHI_MANG_KHAM) continue;
            strInfo += itemOption.getOptionString() + "\n";
        }
        strInfo += "|2|" + template.description;
        return strInfo;
    }

    public List<ItemOption> getDisplayOptions() {
        List<ItemOption> list = new ArrayList<>();
        if (itemOptions.isEmpty()) {
            list.add(OPTION_NULL);
        } else {
            for (ItemOption o : itemOptions) {
                if (o.optionTemplate.id >= ConstItem.OPTION_VIEN_O_10
                        && o.optionTemplate.id <= ConstItem.OPTION_CHI_MANG_KHAM) continue;
                list.add(o.format());
            }
        }
        return list;
    }
     public byte typeIdManh() {
        if (!isManhTS()) {
            return -1;
        }
        switch (this.template.behaviorId()) {
            case 1066:
                return 0;
            case 1067:
                return 1;
            case 1070:
                return 2;
            case 1068:
                return 3;
            case 1069:
                return 4;
            default:
                return -1;
        }
    }
public boolean isDTL() {
        if (this.template.behaviorId() >= 555 && this.template.behaviorId() <= 567) {
            return true;
        }
        return false;
    }
     public String typeName() {
        switch (this.template.type) {
            case 0:
                return "Áo";
            case 1:
                return "Quần";
            case 2:
                return "Găng";
            case 3:
                return "Giày";
            case 4:
                return "Rada";
            default:
                return "";
        }
    }
    public String getContent() {
        return "Yêu cầu sức mạnh " + this.template.strRequire + " trở lên";
    }
    public boolean isManhTS() {
        if (this.template.behaviorId() >= 1066 && this.template.behaviorId() <= 1070) {
            return true;
        } else if (this.template.behaviorId() == -1) {
        }
        return false;
    }

    public boolean isCongThuc() {
        if (this.template.behaviorId() >= 1071 && this.template.behaviorId() <= 1073) {
            return true;
        }
        return false;
    }

    public boolean canConsign() {
        if (!isNotNullItem() || quantity <= 0 || template.behaviorId() == ConstItem.THOI_VANG) return false;
        if (template.type == 5 || template.type == 11 || template.type == 21 || template.type == 23 || template.type == 24) return false;
        boolean marked = itemOptions.stream().anyMatch(o -> o.optionTemplate.id == 86 || o.optionTemplate.id == 87);
        if (marked) return true;
        if (itemOptions.stream().anyMatch(o -> o.optionTemplate.id == 30)) return false;
        return template.type == 12 || template.type == 33 || template.type == 29 || template.type == 27;
    }
    
    public boolean canConsign2() {
        return isNotNullItem() && quantity > 0 && template.type == 5
                && (itemOptions.stream().noneMatch(o -> o.optionTemplate.id == 30)
                    || itemOptions.stream().anyMatch(o -> o.optionTemplate.id == 86 || o.optionTemplate.id == 87));
    }

    public void dispose() {
        this.template = null;
        this.info = null;
        this.content = null;
        if (this.itemOptions != null) {
            for (ItemOption io : this.itemOptions) {
                io.dispose();
            }
            this.itemOptions.clear();
        }
        this.itemOptions = null;
    }

    public short getId() {
        return template.id;
    }

    public byte getType() {
        return template.type;
    }

    public String getName() {
        return template.name;
    }

    public String Name() {
        
       return this.template.name;
    }

}
