package nro.models.player;

import nro.models.item.Item;
import nro.models.item.ItemOption;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class SetClothes {

    public static final int SET_KAIO = 251;
    public static final int SET_CADIC_M = 255;
    public static final int SET_NAIL = 259;
    public static final int SET_GOHAN = 263;
    public static final int SET_CHAMPA = 265;

    private Player player;

    public SetClothes(Player player) {
        this.player = player;
    }

    public byte songoku;
    public byte thienXinHang;
    public byte kirin;

    public byte ocTieu;
    public byte pikkoroDaimao;
    public byte picolo;

    public byte kakarot;
    public byte cadic;
    public byte nappa;

    public byte kaio;
    public byte cadicM;
    public byte nail;
    public byte gohan;
    public byte champa;

    public boolean godClothes;
    public int ctHaiTac = -1;

    public void setup() {
        setDefault();
        long now = System.currentTimeMillis();
        setupSKT(now);
        this.godClothes = true;
        for (int i = 0; i < 5; i++) {
            Item item = this.player.inventory.itemsBody.get(i);
            if (EquipmentBonuses.active(item, now)) {
                if (item.template.behaviorId() > 567 || item.template.behaviorId() < 555) {
                    this.godClothes = false;
                    break;
                }
            } else {
                this.godClothes = false;
                break;
            }
        }
        Item ct = this.player.inventory.itemsBody.get(5);
        if (EquipmentBonuses.active(ct, now)) {
            switch (nro.models.item.ItemIdAliases.behaviorId(ct.template.id)) {
                case 618:
                case 619:
                case 620:
                case 621:
                case 622:
                case 623:
                case 624:
                case 626:
                case 627:
                    this.ctHaiTac = nro.models.item.ItemIdAliases.behaviorId(ct.template.id);
                    break;
            }
        }
    }

    private void setupSKT(long now) {
        for (int i = 0; i < 5; i++) {
            Item item = this.player.inventory.itemsBody.get(i);
            if (EquipmentBonuses.active(item, now)) {
                switch (activationSet(item)) {
                    case 129, 141 -> songoku++;
                    case 127, 139 -> thienXinHang++;
                    case 128, 140 -> kirin++;
                    case 131, 143 -> ocTieu++;
                    case 132, 144 -> pikkoroDaimao++;
                    case 130, 142 -> picolo++;
                    case 135, 138 -> nappa++;
                    case 133, 136 -> kakarot++;
                    case 134, 137 -> cadic++;
                    case SET_KAIO -> kaio++;
                    case SET_CADIC_M -> cadicM++;
                    case SET_NAIL -> nail++;
                    case SET_GOHAN -> gohan++;
                    case SET_CHAMPA -> champa++;
                }
            }
        }
    }

    /** Only the first recognized activation tag on a piece counts. */
    static int activationSet(Item item) {
        for (ItemOption option : item.itemOptions) {
            if (option.optionTemplate == null) continue;
            int id = option.optionTemplate.id;
            if (id >= 127 && id <= 144 || id == SET_KAIO || id == SET_CADIC_M
                    || id == SET_NAIL || id == SET_GOHAN || id == SET_CHAMPA) return id;
        }
        return -1;
    }

    private void setDefault() {
        this.songoku = 0;
        this.thienXinHang = 0;
        this.kirin = 0;
        this.ocTieu = 0;
        this.pikkoroDaimao = 0;
        this.picolo = 0;
        this.kakarot = 0;
        this.cadic = 0;
        this.nappa = 0;
        this.kaio = 0;
        this.cadicM = 0;
        this.nail = 0;
        this.gohan = 0;
        this.champa = 0;
        this.godClothes = false;
        this.ctHaiTac = -1;
    }

    public int getKaioCriticalBonus() {
        return kaio >= 2 ? 10 : 0;
    }

    public int getKaiokenCostReduction() {
        return kaio >= 5 ? 25 : kaio >= 4 ? 10 : 0;
    }

    public int getKaiokenDamageBonus() {
        return kaio >= 5 ? 25 : 0;
    }

    public int getCadicMExplosionDamageBonus() {
        return cadicM >= 5 ? 30 : cadicM >= 4 ? 10 : 0;
    }

    public int getCadicMExplosionRangeBonus() {
        return cadicM >= 2 ? 10 : 0;
    }

    public int getNailCriticalDamageBonus() {
        return nail >= 2 ? 10 : 0;
    }

    public int getNailMasenkoDamageBonus() {
        return nail >= 5 ? 20 : 0;
    }

    public int getNailMasenkoCooldownReduction() {
        return nail >= 5 ? 30 : nail >= 4 ? 10 : 0;
    }

    public int getChampaBossDamageBonus() {
        return champa >= 5 ? 50 : champa >= 4 ? 25 : champa >= 2 ? 10 : 0;
    }

    public int getChampaCriticalDamageBonus() {
        return champa >= 5 ? 20 : 0;
    }

    public int getGohanLuckBonus() {
        return gohan >= 5 ? 300 : 0;
    }

    public void dispose() {
        this.player = null;
    }
}
