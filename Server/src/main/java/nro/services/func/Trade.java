package nro.services.func;

import nro.jdbc.DBService;
import nro.jdbc.daos.HistoryTransactionDAO;
import nro.jdbc.daos.PlayerDAO;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.player.Player;
import nro.server.io.Message;
import nro.services.InventoryService;
import nro.services.ItemService;
import nro.services.PlayerService;
import nro.services.Service;
import nro.utils.Log;
import nro.utils.Util;

import java.io.DataOutputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Build VMN
 */
public class Trade {

    private static final int TIME_TRADE = 180000;

    private Player player1;
    private Player player2;

    private long gold1Before;
    private long gold2Before;
    private List<Item> bag1Before;
    private List<Item> bag2Before;

    private List<Item> itemsBag1;
    private List<Item> itemsBag2;

    private List<Item> itemsTrade1;
    private List<Item> itemsTrade2;
    private List<Byte> itemTradeIndexes1;
    private List<Byte> itemTradeIndexes2;
    private int goldTrade1;
    private int goldTrade2;

    private boolean locked1, locked2, accepted1, accepted2, closed, settling;

    private long lastTimeStart;
    private boolean start;

    public Trade(Player pl1, Player pl2) {
        if (pl1 == null || pl2 == null || pl1 == pl2 || pl1.id == pl2.id
                || pl1.zone == null || pl1.zone != pl2.zone) throw new IllegalArgumentException("Invalid trade participants");
        this.player1 = pl1;
        this.player2 = pl2;
        this.gold1Before = pl1.inventory.gold;
        this.gold2Before = pl2.inventory.gold;
        this.bag1Before = InventoryService.gI().copyItemsBag(player1);
        this.bag2Before = InventoryService.gI().copyItemsBag(player2);
        this.itemsBag1 = InventoryService.gI().copyList(bag1Before);
        this.itemsBag2 = InventoryService.gI().copyList(bag2Before);
        this.itemsTrade1 = new ArrayList<>();
        this.itemsTrade2 = new ArrayList<>();
        this.itemTradeIndexes1 = new ArrayList<>();
        this.itemTradeIndexes2 = new ArrayList<>();
        synchronized (TransactionService.PLAYER_TRADE) {
            if (TransactionService.PLAYER_TRADE.containsKey(pl1) || TransactionService.PLAYER_TRADE.containsKey(pl2)) {
                throw new IllegalStateException("Player already trading");
            }
            TransactionService.PLAYER_TRADE.put(pl1, this);
            TransactionService.PLAYER_TRADE.put(pl2, this);
        }
    }

    public synchronized void openTabTrade() {
        if (closed || start) return;
        this.lastTimeStart = System.currentTimeMillis();
        this.start = true;
        Message msg;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(1);
            msg.writer().writeInt((int) player1.id);
            player2.sendMessage(msg);
            msg.cleanup();

            msg = new Message(-86);
            msg.writer().writeByte(1);
            msg.writer().writeInt((int) player2.id);
            player1.sendMessage(msg);
            msg.cleanup();
            Service.getInstance().hideWaitDialog(player1);
            Service.getInstance().hideWaitDialog(player2);
        } catch (Exception e) {
        }
    }

    public synchronized void addItemTrade(Player pl, byte index, int quantity) {
        if (!activeParticipant(pl) || (pl == player1 ? locked1 : locked2) || quantity < 0) return;
        if (index == -1) {
            if (quantity > pl.inventory.gold) return;
            if (pl == player1) goldTrade1 = quantity; else goldTrade2 = quantity;
            return;
        }
        List<Item> bag = pl == player1 ? itemsBag1 : itemsBag2;
        if (index < 0 || index >= bag.size()) return;
        Item item = bag.get(index);
        quantity = quantity == 0 ? 1 : quantity;
        Player other = pl == player1 ? player2 : player1;
        if (!item.isNotNullItem() || quantity > item.quantity || (!other.isVersionAbove(222) && quantity > 255)
                || (pl == player1 ? itemsTrade1 : itemsTrade2).size() >= bag.size()) return;
        if (isItemCannotTran(item)) { removeItemTrade(pl, index); return; }
        Item offered = ItemService.gI().copyItem(item); offered.quantity = quantity;
        if (item.quantity == quantity) bag.set(index, ItemService.gI().createItemNull());
        else item.quantity -= quantity;
        (pl == player1 ? itemsTrade1 : itemsTrade2).add(offered);
        (pl == player1 ? itemTradeIndexes1 : itemTradeIndexes2).add(index);
    }

    private boolean participant(Player pl) {
        return !closed && !settling && (pl == player1 || pl == player2);
    }

    static boolean available(Player player) {
        if (player == null || !player.loaded || player.beforeDispose || player.isDisposed()
                || player.isUseMaBaoVe || player.zone == null || player.isDie()) return false;
        var session = player.getSession();
        return session == null || (session.connected && session.actived);
    }

    private boolean validState() {
        return available(player1) && available(player2) && player1.zone == player2.zone
                && !Util.canDoWithTime(lastTimeStart, TIME_TRADE);
    }

    private boolean activeParticipant(Player pl) {
        if (!participant(pl) || !start) return false;
        if (!validState()) { cancelTrade(); return false; }
        return true;
    }

    private void removeItemTrade(Player pl, byte index) {
        Message msg;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(2);
            msg.writer().write(index);
            pl.sendMessage(msg);
            msg.cleanup();
            Service.getInstance().sendThongBao(pl, "Không thể giao dịch vật phẩm này");
        } catch (Exception e) {
        }
    }

    public synchronized void removeOfferedItem(Player pl, byte index) {
        if (!activeParticipant(pl) || (pl == player1 ? locked1 : locked2)) return;
        List<Item> items = pl.equals(player1) ? itemsTrade1 : itemsTrade2;
        List<Byte> indexes = pl.equals(player1) ? itemTradeIndexes1 : itemTradeIndexes2;
        List<Item> bag = pl.equals(player1) ? itemsBag1 : itemsBag2;
        List<Item> originalBag = pl.equals(player1) ? bag1Before : bag2Before;
        if (index < 0 || index >= bag.size()) {
            return;
        }
        boolean removed = false;
        for (int i = indexes.size() - 1; i >= 0; i--) {
            if (indexes.get(i) == index) {
                indexes.remove(i);
                items.remove(i);
                removed = true;
            }
        }
        if (removed) {
            bag.set(index, ItemService.gI().copyItem(originalBag.get(index)));
            accepted1 = accepted2 = false;
        }
    }

    private boolean isItemCannotTran(Item item) {
        for (ItemOption io : item.itemOptions) {
            if (io.optionTemplate.id == 30) {
                return true;
            }
        }
        switch (item.template.type) {
            // case 27: //
            // if (item.template.id != 590 && item.template.id == 921) {
            // return true;
            // } else {
            // return false;
            // }
            case 5: // cải trang
            case 6: // đậu thần
            case 7: // sách skill
            case 8: // vật phẩm nhiệm vụ
            case 11: // flag bag
            case 13: // bùa
            case 22: // vệ tinh
            case 23: // ván bay
            case 24: // ván bay vip
            case 28: // cờ
            case 31: // bánh trung thu, bánh tết
            case 32: // giáp tập luyện
            case 33: // thẻ rada
            case 21:// mini pet
            case 75:
                return true;
            default:
                return false;
        }
    }

    public boolean isMinipet(int id) {
        switch (id) {
            case 936:
            case 892:
            case 893:
            case 942:
            case 943:
            case 944:
            case 967:
            case 1039:
            case 1040:
            case 1046:
            case 916:
            case 917:
            case 918:
            case 919:
            case 1188:
            case 1202:
            case 1203:
            case 1207:
            case 1213:
            case 1243:
            case 1244:
                return true;
        }
        return false;
    }

    public synchronized void cancelTrade() {
        if (closed || settling) return;
        String notifiText = "Giao dịch bị hủy bỏ";
        Service.getInstance().sendThongBao(player1, notifiText);
        Service.getInstance().sendThongBao(player2, notifiText);
        closeTab();
        dispose();
    }

    private void closeTab() {
        Message msg;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(7);
            player1.sendMessage(msg);
            player2.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public synchronized void dispose() {
        if (closed) return;
        closed = true;
        player1.playerTradeId = -1;
        player2.playerTradeId = -1;
        TransactionService.PLAYER_TRADE.remove(player1, this);
        TransactionService.PLAYER_TRADE.remove(player2, this);
        this.player1 = null;
        this.player2 = null;
        this.itemsBag1 = null;
        this.itemsBag2 = null;
        this.itemsTrade1 = null;
        this.itemsTrade2 = null;
        this.itemTradeIndexes1 = null;
        this.itemTradeIndexes2 = null;
    }

    public synchronized void lockTran(Player pl) {
        if (!activeParticipant(pl) || (pl == player1 ? locked1 : locked2)) return;
        if (pl == player1) locked1 = true; else locked2 = true;
        Message msg;
        try {
            msg = new Message(-86);
            DataOutputStream ds = msg.writer();
            ds.writeByte(6);
            if (pl.equals(player1)) {
                ds.writeInt(goldTrade1);
                ds.writeByte(itemsTrade1.size());
                for (Item item : itemsTrade1) {
                    ds.writeShort(item.template.id);
                    if (player2.isVersionAbove(222)) {
                        ds.writeInt(item.quantity);
                    } else {
                        ds.writeByte(item.quantity);
                    }
                    List<ItemOption> itemOptions = item.getDisplayOptions();
                    ds.writeByte(itemOptions.size());
                    for (ItemOption io : itemOptions) {
                        ds.writeShort(io.optionTemplate.id);
                        ds.writeShort(io.param);
                    }
                }
                ds.flush();
                player2.sendMessage(msg);
            } else {
                ds.writeInt(goldTrade2);
                ds.writeByte(itemsTrade2.size());
                for (Item item : itemsTrade2) {
                    ds.writeShort(item.template.id);
                    if (player1.isVersionAbove(222)) {
                        ds.writeInt(item.quantity);
                    } else {
                        ds.writeByte(item.quantity);
                    }
                    List<ItemOption> itemOptions = item.getDisplayOptions();
                    ds.writeByte(itemOptions.size());
                    for (ItemOption io : itemOptions) {
                        ds.writeShort(io.optionTemplate.id);
                        ds.writeShort(io.param);
                    }
                }
                ds.flush();
                player1.sendMessage(msg);
            }
            msg.cleanup();
        } catch (Exception e) {
            Log.error(Trade.class, e);
        }
    }

    public synchronized void acceptTrade(Player pl) {
        if (!activeParticipant(pl) || !locked1 || !locked2) return;
        if (pl == player1) accepted1 = true; else accepted2 = true;
        if (!accepted1 || !accepted2) return;
        Player first = player1.id < player2.id ? player1 : player2;
        Player second = first == player1 ? player2 : player1;
        synchronized (first) {
            synchronized (second) {
                synchronized (first.inventory.itemsBag) {
                    synchronized (second.inventory.itemsBag) {
                        startTrade();
                    }
                }
            }
        }
    }

    private boolean unchanged(List<Item> current, List<Item> before) {
        if (current.size() != before.size()) return false;
        for (int i = 0; i < current.size(); i++) {
            if (!InventoryService.gI().sameItem(current.get(i), before.get(i))) return false;
        }
        return true;
    }

    private void startTrade() {
        settling = true;
        try {
            settleTrade();
        } finally {
            // Persistence may already have committed when a client refresh fails.
            // Always retire the confirmation so it can never spend the offer twice.
            try { closeTab(); } finally { dispose(); }
        }
    }

    private void settleTrade() {
        byte status = SUCCESS;
        if (!validState()
                || !unchanged(player1.inventory.itemsBag, bag1Before)
                || !unchanged(player2.inventory.itemsBag, bag2Before)
                || goldTrade1 > player1.inventory.gold || goldTrade2 > player2.inventory.gold) status = FAIL_CHANGED;
        else if (player1.inventory.gold - goldTrade1 > player1.inventory.getGoldLimit() - goldTrade2) status = FAIL_MAX_GOLD_PLAYER1;
        else if (player2.inventory.gold - goldTrade2 > player2.inventory.getGoldLimit() - goldTrade1) status = FAIL_MAX_GOLD_PLAYER2;
        if (status == SUCCESS) {
            for (Item item : itemsTrade1) {
                if (!InventoryService.gI().addItemList(itemsBag2, ItemService.gI().copyItem(item), 0)) {
                    status = FAIL_NOT_ENOUGH_BAG_P2; break;
                }
            }
        }
        if (status == SUCCESS) {
            for (Item item : itemsTrade2) {
                if (!InventoryService.gI().addItemList(itemsBag1, ItemService.gI().copyItem(item), 0)) {
                    status = FAIL_NOT_ENOUGH_BAG_P1; break;
                }
            }
        }
        if (status == SUCCESS) {
            gold1Before = player1.inventory.gold; gold2Before = player2.inventory.gold;
            List<Item> original1 = player1.inventory.itemsBag, original2 = player2.inventory.itemsBag;
            player1.inventory.gold = gold1Before - goldTrade1 + goldTrade2;
            player2.inventory.gold = gold2Before - goldTrade2 + goldTrade1;
            List<Item> rollback1 = new ArrayList<>(original1), rollback2 = new ArrayList<>(original2);
            original1.clear(); original1.addAll(itemsBag1); original2.clear(); original2.addAll(itemsBag2);
            try {
                persistTrade();
            } catch (Exception error) {
                player1.inventory.gold = gold1Before; player2.inventory.gold = gold2Before;
                original1.clear(); original1.addAll(rollback1); original2.clear(); original2.addAll(rollback2);
                status = FAIL_SAVE;
                Log.error(Trade.class, error);
            }
            refreshPlayer(player1); refreshPlayer(player2);
        }
        sendNotifyTrade(status);
    }

    private void refreshPlayer(Player player) {
        try {
            InventoryService.gI().sendItemBags(player);
            PlayerService.gI().sendInfoHpMpMoney(player);
        } catch (Exception error) {
            Log.error(Trade.class, error);
        }
    }

    Connection openTradeConnection() throws SQLException {
        return DBService.gI().getConnectionForSaveHistory();
    }

    void persistTrade() throws SQLException {
        Connection con = openTradeConnection();
        try { persistTrade(con); }
        finally {
            // Releasing a committed connection must not make settlement restore pre-trade memory.
            try { con.close(); } catch (SQLException error) { Log.error(Trade.class, error); }
        }
    }

    void persistTrade(Connection con) throws SQLException {
        con.setAutoCommit(false);
        try {
            if (!player1.loaded || !player2.loaded) throw new SQLException("Trade participant is not loaded");
            PlayerDAO.saveBag(con, player1); PlayerDAO.saveBag(con, player2);
            HistoryTransactionDAO.insert(con, player1, player2, goldTrade1, goldTrade2, itemsTrade1, itemsTrade2,
                    bag1Before, bag2Before, itemsBag1, itemsBag2, gold1Before, gold2Before,
                    player1.inventory.gold, player2.inventory.gold);
            con.commit();
        } catch (Exception error) {
            con.rollback();
            if (error instanceof SQLException sql) throw sql;
            throw new SQLException("Cannot persist trade", error);
        }
    }

    private static final byte SUCCESS = 0;
    private static final byte FAIL_CHANGED = 5, FAIL_SAVE = 6;
    private static final byte FAIL_MAX_GOLD_PLAYER1 = 1;
    private static final byte FAIL_MAX_GOLD_PLAYER2 = 2;
    private static final byte FAIL_NOT_ENOUGH_BAG_P1 = 3;
    private static final byte FAIL_NOT_ENOUGH_BAG_P2 = 4;

    private void sendNotifyTrade(byte status) {
        switch (status) {
            case FAIL_CHANGED:
            case FAIL_SAVE:
                Service.getInstance().sendThongBao(player1, "Giao dịch bị hủy, vật phẩm hoặc số dư đã thay đổi hoặc chưa lưu được dữ liệu");
                Service.getInstance().sendThongBao(player2, "Giao dịch bị hủy, vật phẩm hoặc số dư đã thay đổi hoặc chưa lưu được dữ liệu");
                break;
            case SUCCESS:
                Service.getInstance().sendThongBao(player1, "Giao dịch thành công");
                Service.getInstance().sendThongBao(player2, "Giao dịch thành công");
                break;
            case FAIL_MAX_GOLD_PLAYER1:
                Service.getInstance().sendThongBao(player1,
                        "Giao dịch thất bại do số lượng vàng sau giao dịch vượt tối đa");
                Service.getInstance().sendThongBao(player2,
                        "Giao dịch thất bại do số lượng vàng " + player1.name + " sau giao dịch vượt tối đa");
                break;
            case FAIL_MAX_GOLD_PLAYER2:
                Service.getInstance().sendThongBao(player2,
                        "Giao dịch thất bại do số lượng vàng sau giao dịch vượt tối đa");
                Service.getInstance().sendThongBao(player1,
                        "Giao dịch thất bại do số lượng vàng " + player2.name + " sau giao dịch vượt tối đa");
                break;
            case FAIL_NOT_ENOUGH_BAG_P1:
                Service.getInstance().sendThongBao(player1, "Giao dịch thất bại do không đủ ô trống hành trang");
                Service.getInstance().sendThongBao(player2,
                        "Giao dịch thất bại do " + player1.name + " không đủ chỗ ô hành trang");
                break;
            case FAIL_NOT_ENOUGH_BAG_P2:
                Service.getInstance().sendThongBao(player2, "Giao dịch thất bại do không đủ ô trống hành trang");
                Service.getInstance().sendThongBao(player1,
                        "Giao dịch thất bại do " + player2.name + " không đủ chỗ ô hành trang");
                break;
        }
    }

    public synchronized void update() {
        if (!closed && !settling && this.start && !validState()) {
            this.cancelTrade();
        }
    }
}
