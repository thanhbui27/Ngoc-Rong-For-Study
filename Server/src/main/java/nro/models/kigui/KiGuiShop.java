package nro.models.kigui;

import nro.dialog.ConfirmDialog;
import nro.manager.KiGuiManager;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.player.Player;
import nro.server.io.Message;
import nro.services.InventoryService;
import nro.services.ItemService;
import nro.services.NpcService;
import nro.services.Service;
import nro.utils.Log;
import java.io.DataOutputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;

public class KiGuiShop {
    private static final KiGuiShop INSTANCE = new KiGuiShop();
    private static final int PAGE_SIZE = 20, MAX_PAGES = 127;
    private final List<KiGuiItem> list = new ArrayList<>();
    private final Map<Long, KiGuiItem> mapItemsExpired = new HashMap<>();
    private record Selection(Item source, Item snapshot) { }
    private final Map<Player, Map<Short, Selection>> selections = new WeakHashMap<>();
    private final Map<Player, Integer> selectionCounters = new WeakHashMap<>();
    private int nextId;
    public String[] tabName = {"Trang bị", "Phụ kiện", "Hỗ trợ", "Linh tinh", "Của bạn"};
    public String[] tabNameSuKien = {"1", "2", "3", "4", "Của bạn"};
    public static KiGuiShop getInstance() { return INSTANCE; }
    public synchronized List<KiGuiItem> getList() { return List.copyOf(list); }

    // Lock order is always actor -> shop. No operation takes another player's lock.
    public void handler(Player player, Message message) {
        if (player == null || message == null) return;
        synchronized (player) { synchronized (this) {
            if (!available(player)) return;
            try {
                var input = message.reader();
                switch (input.readByte()) {
                    case 0 -> {
                        short id = input.readShort(); byte currency = input.readByte(); int price = input.readInt();
                        int quantity = player.isVersionAbove(222) ? input.readInt() : input.readUnsignedByte();
                        consign(player, id, currency, price, quantity);
                    }
                    case 1 -> cancelConsign(player, input.readShort());
                    case 2 -> getMoney(player, input.readShort());
                    case 3 -> buy(player, input.readShort(), input.readByte(), input.readInt());
                    case 4 -> nextPage(player, input.readByte(), input.readByte());
                    case 5 -> upTop(player, input.readShort());
                    default -> { }
                }
            } catch (IOException error) { Log.error(KiGuiShop.class, error); }
        } }
    }

    private boolean available(Player player) {
        if (!player.loaded || player.beforeDispose || player.isDisposed() || player.isUseMaBaoVe) return false;
        var session = player.getSession();
        return session == null || (session.connected && session.actived);
    }

    private boolean expired(Item item) {
        return item.itemOptions.stream().anyMatch(o -> o.optionTemplate.id == 93
                && System.currentTimeMillis() - item.createTime >= Math.max(0L, o.param) * 86_400_000L);
    }

    private boolean canConsign(Player player, Item item) {
        return !expired(item) && (player.isShopKiGuiSuKien ? item.canConsign2() : item.canConsign());
    }

    private boolean hasOption(Item item, int id) {
        return item.itemOptions.stream().anyMatch(o -> o.optionTemplate.id == id);
    }

    private boolean currencyAllowed(Item item, byte currency) {
        boolean gold = hasOption(item, 86), gems = hasOption(item, 87);
        return (currency == 0 || currency == 1) && (!(gold || gems) || (currency == 0 ? gold : gems));
    }

    public synchronized void addItem(KiGuiItem item) {
        if (item.getConsignID() < 0 || item.getConsignID() > Short.MAX_VALUE
                || list.stream().anyMatch(existing -> existing.getConsignID() == item.getConsignID()))
            throw new IllegalArgumentException("Invalid or duplicate consignment ID");
        list.add(item); nextId = Math.max(nextId, item.getConsignID() + 1);
    }

    public synchronized void addExpiredItem(KiGuiItem item) { mapItemsExpired.put(item.getConsignorID(), item); }

    public synchronized KiGuiItem findItemConsign(long owner, short id) {
        return list.stream().filter(item -> item.getConsignID() == id && item.getConsignorID() == owner).findFirst().orElse(null);
    }

    private KiGuiItem find(Player player, short id) {
        return list.stream().filter(item -> item.getConsignID() == id && item.isSuKien() == player.isShopKiGuiSuKien)
                .findFirst().orElse(null);
    }

    private KiGuiItem copy(KiGuiItem source) {
        KiGuiItem item = ItemService.gI().convertToConsignmentItem(source);
        item.setConsignID(source.getConsignID()); item.setConsignorID(source.getConsignorID());
        item.setPriceGold(source.getPriceGold()); item.setPriceGem(source.getPriceGem()); item.setTab(source.getTab());
        item.setSold(source.getSold()); item.setUpTop(source.isUpTop()); item.setTimeConsign(source.getTimeConsign());
        item.setConsignName(source.getConsignName()); item.setSuKien(source.isSuKien()); return item;
    }

    void persist(Player player, KiGuiItem before, KiGuiItem after) throws SQLException {
        KiGuiManager.getInstance().saveChange(player, before, after);
    }

    private boolean commit(Player player, KiGuiItem before, KiGuiItem after, List<Item> staged, int gem, int ruby) {
        List<Item> bag = player.inventory.itemsBag;
        synchronized (bag) {
            List<Item> previous = new ArrayList<>(bag);
            int oldGem = player.inventory.gem, oldRuby = player.inventory.ruby;
            bag.clear(); bag.addAll(staged); player.inventory.gem = gem; player.inventory.ruby = ruby;
            try { persist(player, before, after); }
            catch (Exception error) {
                bag.clear(); bag.addAll(previous); player.inventory.gem = oldGem; player.inventory.ruby = oldRuby;
                Log.error(KiGuiShop.class, error); notify(player, "Chưa lưu được ký gửi, tài sản của bạn được giữ nguyên");
                return false;
            }
            if (before != null) list.remove(before);
            if (after != null) list.add(after);
            return true;
        }
    }

    private void notify(Player player, String text) { Service.gI().sendThongBao(player, text); }
    private void refresh(Player player) {
        try { InventoryService.gI().sendItemBags(player); Service.gI().sendMoney(player); }
        catch (Exception error) { Log.error(KiGuiShop.class, error); }
        show(player);
    }

    private boolean consume(List<Item> bag, int legacyId, int amount) {
        long total = bag.stream().filter(i -> i.isNotNullItem() && i.template.behaviorId() == legacyId)
                .mapToLong(i -> i.quantity).sum();
        if (amount < 0 || total < amount) return false;
        for (int i = 0; i < bag.size() && amount > 0; i++) {
            Item item = bag.get(i);
            if (!item.isNotNullItem() || item.template.behaviorId() != legacyId) continue;
            int used = Math.min(amount, item.quantity); item.quantity -= used; amount -= used;
            if (item.quantity == 0) bag.set(i, ItemService.gI().createItemNull());
        }
        return true;
    }

    private void consign(Player player, short handle, byte currency, int price, int quantity) {
        Selection selected = selections.getOrDefault(player, Map.of()).get(handle);
        if (selected == null || quantity <= 0 || quantity > 99 || price < 1 || price > 2_000_000_000) {
            notify(player, "Chọn vật phẩm trong tab Của bạn, số lượng 1-99 và giá 1-2 tỷ"); return;
        }
        Item source = selected.source;
        int index = player.inventory.itemsBag.indexOf(source);
        if (index < 0 || !InventoryService.gI().sameItem(source, selected.snapshot)
                || source.quantity < quantity || !canConsign(player, source) || !currencyAllowed(source, currency)) {
            notify(player, "Vật phẩm hoặc loại tiền đã thay đổi, hãy mở lại ký gửi"); return;
        }
        if ((source.template.behaviorId() == 933 && (source.quantity != 1 || quantity != 1))
                || list.stream().filter(i -> i.getConsignorID() == player.id).count() >= PAGE_SIZE * MAX_PAGES - player.inventory.itemsBag.size()
                || nextId > Short.MAX_VALUE) {
            notify(player, "Không thể ký gửi thêm vật phẩm"); return;
        }
        byte tab = getTabByType(source.template.type);
        if (list.stream().filter(i -> i.getTab() == tab && i.getSold() == 0 && i.isSuKien() == player.isShopKiGuiSuKien).count()
                >= PAGE_SIZE * MAX_PAGES) { notify(player, "Tab ký gửi đã đầy"); return; }
        List<Item> staged = InventoryService.gI().copyItemsBag(player);
        if (!consume(staged, 457, 1)) { notify(player, "Phí ký gửi là 1 thỏi vàng"); return; }
        Item remaining = staged.get(index); remaining.quantity -= quantity;
        if (remaining.quantity == 0) staged.set(index, ItemService.gI().createItemNull());
        KiGuiItem listing = ItemService.gI().convertToConsignmentItem(source);
        listing.quantity = quantity; listing.setConsignID(nextId++); listing.setConsignorID(player.id);
        listing.setPriceGold(currency == 0 ? price : -1); listing.setPriceGem(currency == 1 ? price : -1);
        listing.setTimeConsign(System.currentTimeMillis()); listing.setTab(tab); listing.setConsignName(player.name);
        listing.setSuKien(player.isShopKiGuiSuKien);
        if (commit(player, null, listing, staged, player.inventory.gem, player.inventory.ruby)) {
            selections.remove(player); notify(player, "Ký gửi thành công, phí 1 thỏi vàng đã được thu"); refresh(player);
        }
    }

    private void cancelConsign(Player player, short id) {
        KiGuiItem item = find(player, id);
        if (item == null || item.getConsignorID() != player.id || item.getSold() != 0) {
            notify(player, "Đơn không tồn tại hoặc đã bán"); return;
        }
        List<Item> staged = InventoryService.gI().copyItemsBag(player);
        if (!InventoryService.gI().addItemList(staged, ItemService.gI().copyItem(item), 0)) {
            notify(player, "Hành trang không đủ chỗ nhận lại vật phẩm"); return;
        }
        if (commit(player, item, null, staged, player.inventory.gem, player.inventory.ruby)) {
            notify(player, "Đã nhận lại vật phẩm ký gửi"); refresh(player);
        }
    }

    public void buy(Player player, short id, byte currency, int quotedPrice) {
        synchronized (player) { synchronized (this) {
            if (!available(player)) return;
            KiGuiItem item = find(player, id);
            if (item == null || item.getSold() != 0 || item.quantity <= 0 || item.getConsignorID() == player.id || expired(item)) {
                notify(player, "Đơn không tồn tại, đã bán, hết hạn hoặc là của bạn"); return;
            }
            int price = currency == 0 ? item.getPriceGold() : currency == 1 ? item.getPriceGem() : -1;
            if (price < 1 || quotedPrice != price || (currency == 1 && player.inventory.gem < price)) {
                notify(player, "Giá hoặc loại tiền không hợp lệ, hãy mở lại ký gửi"); return;
            }
            List<Item> staged = InventoryService.gI().copyItemsBag(player);
            if (currency == 0 && !consume(staged, 457, price)) { notify(player, "Không đủ thỏi vàng"); return; }
            if (!InventoryService.gI().addItemList(staged, ItemService.gI().copyItem(item), 0)) {
                notify(player, "Hành trang không đủ chỗ"); return;
            }
            KiGuiItem sold = copy(item); sold.setSold(1);
            if (commit(player, item, sold, staged, player.inventory.gem - (currency == 1 ? price : 0), player.inventory.ruby)) {
                notify(player, "Mua vật phẩm ký gửi thành công"); refresh(player);
            }
        } }
    }

    public void getMoney(Player player, short id) {
        synchronized (player) { synchronized (this) {
            if (!available(player)) return;
            KiGuiItem item = find(player, id);
            if (item == null || item.getConsignorID() != player.id || item.getSold() != 1) return;
            List<Item> staged = InventoryService.gI().copyItemsBag(player);
            int gem = player.inventory.gem;
            if (item.getPriceGold() > 0 && item.getPriceGem() <= 0) {
                Item bars = ItemService.gI().createLegacyItem((short) 457, item.getPriceGold());
                if (!InventoryService.gI().addItemList(staged, bars, 0)) { notify(player, "Hành trang không đủ chỗ nhận tiền"); return; }
            } else if (item.getPriceGem() > 0 && item.getPriceGold() <= 0) {
                long amount = (long) gem + item.getPriceGem();
                if (gem < 0 || amount > Integer.MAX_VALUE) { notify(player, "Ngọc sau khi nhận vượt giới hạn"); return; }
                gem = (int) amount;
            } else { notify(player, "Đơn ký gửi có giá không hợp lệ"); return; }
            if (commit(player, item, null, staged, gem, player.inventory.ruby)) {
                notify(player, "Đã nhận đủ tiền bán, phí ký gửi đã thu khi đăng"); refresh(player);
            }
        } }
    }

    private void upTop(Player player, short id) {
        new ConfirmDialog("Đưa đơn của bạn lên đầu trang? Phí 50 hồng ngọc.", () -> {
            synchronized (player) { synchronized (this) {
                if (!available(player)) return;
                KiGuiItem item = find(player, id);
                if (item == null || item.getConsignorID() != player.id || item.getSold() != 0 || item.isUpTop()
                        || player.inventory.ruby < 50) { notify(player, "Không thể up top đơn này hoặc thiếu hồng ngọc"); return; }
                KiGuiItem changed = copy(item); changed.setUpTop(true);
                if (commit(player, item, changed, InventoryService.gI().copyItemsBag(player), player.inventory.gem, player.inventory.ruby - 50))
                    refresh(player);
            } }
        }).show(player);
    }

    private byte getTabByType(byte type) { return (byte) (type < 2 || type == 3 ? 0 : type == 2 || type == 4 ? 1 : type == 12 ? 3 : 2); }

    private List<KiGuiItem> tabItems(Player player, byte tab) {
        List<KiGuiItem> items = new ArrayList<>();
        list.stream().filter(item -> item.isSuKien() == player.isShopKiGuiSuKien
                && (tab == 4 ? item.getConsignorID() == player.id : item.getTab() == tab && item.getSold() == 0 && !expired(item)))
                .sorted(Comparator.comparing(KiGuiItem::isUpTop).reversed().thenComparing(Comparator.comparingLong(KiGuiItem::getTimeConsign).reversed())
                        .thenComparingInt(KiGuiItem::getConsignID)).forEach(items::add);
        if (tab == 4) {
            Map<Short, Selection> selected = new HashMap<>();
            int nextSelection = selectionCounters.getOrDefault(player, -1);
            for (int i = 0; i < player.inventory.itemsBag.size(); i++) {
                Item item = player.inventory.itemsBag.get(i);
                if (!item.isNotNullItem() || !canConsign(player, item)) continue;
                short handle = (short) nextSelection;
                nextSelection = nextSelection == Short.MIN_VALUE ? -1 : nextSelection - 1;
                selected.put(handle, new Selection(item, ItemService.gI().copyItem(item)));
                KiGuiItem shown = ItemService.gI().convertToConsignmentItem(item);
                shown.setConsignID(handle); shown.setConsignorID(-1); items.add(shown);
            }
            selections.put(player, selected);
            selectionCounters.put(player, nextSelection);
        }
        return items;
    }

    private int pages(List<KiGuiItem> items) { return Math.max(1, (items.size() + PAGE_SIZE - 1) / PAGE_SIZE); }
    private List<KiGuiItem> page(List<KiGuiItem> items, int number) {
        return items.subList(Math.min(number * PAGE_SIZE, items.size()), Math.min((number + 1) * PAGE_SIZE, items.size()));
    }

    private void writeItem(DataOutputStream output, Player player, KiGuiItem item, boolean nextPage) throws IOException {
        output.writeShort(item.template.id); output.writeShort(item.getConsignID());
        output.writeInt(item.getPriceGold()); output.writeInt(item.getPriceGem());
        output.writeByte(item.getConsignorID() == -1 ? 0 : item.getConsignorID() == player.id ? item.getSold() == 1 ? 2 : 1 : 0);
        if (player.isVersionAbove(222)) output.writeInt(item.quantity); else output.writeByte(item.quantity);
        output.writeByte(item.getConsignorID() == player.id ? 0 : 1);
        List<ItemOption> options = item.getDisplayOptions(); output.writeByte(options.size());
        for (ItemOption option : options) { output.writeShort(option.optionTemplate.id); output.writeShort(option.param); }
        if (!nextPage) output.writeByte(0); // new-item marker belongs only to the initial shop packet.
        output.writeByte(0); // no costume preview override.
        if (!nextPage && player.isVersionAbove(237)) output.writeUTF(item.getConsignName());
    }

    public void nextPage(Player player, byte tab, int number) {
        synchronized (player) { synchronized (this) {
            if (tab < 0 || tab >= tabName.length || number < 0) return;
            List<KiGuiItem> items = tabItems(player, tab);
            if (number >= pages(items)) return;
            Message message = new Message(-100);
            try {
                var output = message.writer(); output.writeByte(tab); output.writeByte(pages(items)); output.writeByte(number);
                List<KiGuiItem> page = page(items, number); output.writeByte(page.size());
                for (KiGuiItem item : page) writeItem(output, player, item, true);
                player.sendMessage(message);
            } catch (Exception error) { Log.error(KiGuiShop.class, error); }
            finally { message.cleanup(); }
        } }
    }

    public void show(Player player) {
        synchronized (player) { synchronized (this) {
            Message message = new Message(-44);
            try {
                var output = message.writer(); output.writeByte(2); output.writeByte(tabName.length);
                for (byte tab = 0; tab < tabName.length; tab++) {
                    List<KiGuiItem> items = tabItems(player, tab);
                    output.writeUTF(player.isShopKiGuiSuKien ? tabNameSuKien[tab] : tabName[tab]); output.writeByte(pages(items));
                    List<KiGuiItem> page = page(items, 0); output.writeByte(page.size());
                    for (KiGuiItem item : page) writeItem(output, player, item, false);
                }
                player.sendMessage(message);
            } catch (Exception error) { Log.error(KiGuiShop.class, error); }
            finally { message.cleanup(); }
        } }
    }

    public int getDaysExpried(Long created) { return (int) ((System.currentTimeMillis() - created) / 86_400_000L); }
    public synchronized void showExpiringItems(Player player) {
        KiGuiItem item = mapItemsExpired.get(player.id);
        if (item == null) { notify(player, "Không có vật phẩm nào sắp hết hạn ký gửi"); return; }
        NpcService.gI().createMenuConMeo(player, -1, -1,
                "Vật phẩm ký gửi sắp hết hạn của bạn: " + item.template.name + "\nHãy kiểm tra và nhận lại vật phẩm.", "OK");
    }
    public synchronized void sendExpirationNotification(Player player) {
        if (mapItemsExpired.containsKey(player.id)) notify(player, "Bạn có vật phẩm sắp hết hạn ký gửi tại siêu thị");
    }
}
