package nro.models.player;

import lombok.Getter;
import lombok.Setter;
import nro.consts.ConstNpc;
import nro.models.npc.Npc;
import nro.models.item.Item;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 *
 *
 */
public class IDMark {

    public record Sale(int where, int index, Item item, Item snapshot) { }
    @Getter
    @Setter
    private Sale pendingSale;

    public record ItemConfirmation(int where, int index, Item item, Item snapshot) { }
    @Getter @Setter
    private ItemConfirmation pendingItemUse;
    @Getter @Setter
    private ItemConfirmation pendingItemThrow;

    private int typeChangeMap; // capsule, ngọc rồng đen...
    private int indexMenu; // menu npc
    private int typeInput; // input
    private int shopId; // shop ope
    private byte typeLuckyRound; // type lucky round
    @Getter
    @Setter
    private short idItemUpToTop;
    public boolean isUseTuiBaoVeNangCap;

    public void setTypeLuckyRound(byte type) {
        this.typeLuckyRound = type;
    }

    public byte getTypeLuckyRound() {
        return this.typeLuckyRound;
    }

    public int getIndexMenu() {
        return indexMenu;
    }

    public void setIndexMenu(int indexMenu) {
        this.indexMenu = indexMenu;
    }

    public boolean isBaseMenu() {
        return this.indexMenu == ConstNpc.BASE_MENU;
    }

    public void setTypeInput(int typeInput) {
        this.typeInput = typeInput;
    }

    public int getTypeInput() {
        return this.typeInput;
    }

    public void setShopId(int shopId) {
        this.shopId = shopId;
    }

    public int getShopId() {
        return this.shopId;
    }

    public int getTypeChangeMap() {
        return typeChangeMap;
    }

    public void setTypeChangeMap(int typeChangeMap) {
        this.typeChangeMap = typeChangeMap;
    }

    private Npc npcChose; //npc mở
    
    public Npc getNpcChose() {
        return this.npcChose;
    }

    public void setNpcChose(Npc npc) {
        this.npcChose = npc;
    }
}
