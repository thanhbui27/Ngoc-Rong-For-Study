package nro.services.func;

import nro.models.item.Item;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class CombineNew {

    public long lastTimeCombine;

    public List<Item> itemsCombine;
    public int typeCombine;
    int preparedType = -1;
    final List<Item> preparedItems = new ArrayList<>();

    public int goldCombine;
    public int gemCombine;
    public float ratioCombine;
    public int countDaNangCap;
    public short countDaBaoVe;

    public CombineNew() {
        this.itemsCombine = new ArrayList<>();
    }

    public void setTypeCombine(int type) {
        clearItemCombine();
        clearParamCombine();
        this.typeCombine = type;
    }

    public void clearItemCombine() {
        this.itemsCombine.clear();
        this.preparedItems.clear();
        this.preparedType = -1;
    }

    public void clearParamCombine() {
        this.goldCombine = 0;
        this.gemCombine = 0;
        this.ratioCombine = 0;
        this.countDaNangCap = 0;
        this.countDaBaoVe = 0;
    }

    public void dispose() {
        clearItemCombine();
        this.itemsCombine = null;
    }
}
