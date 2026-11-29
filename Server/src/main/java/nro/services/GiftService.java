package nro.services;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import nro.jdbc.DBService;
import nro.jdbc.daos.PlayerDAO;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.player.Player;
import nro.utils.Log;
import org.json.JSONArray;
import org.json.JSONObject;

public class GiftService {
    private static final GiftService INSTANCE = new GiftService();
    GiftService() { }
    public static GiftService gI() { return INSTANCE; }
    Connection openConnection() throws SQLException { return DBService.gI().getConnectionForGame(); }

    public void use(Player player, String code) {
        if (player == null || player.inventory == null || !player.loaded || player.beforeDispose || player.isDisposed()) return;
        if (code == null || !code.matches("[a-zA-Z0-9]{5,30}")) {
            Service.gI().sendThongBaoOK(player, "Mã quà tặng gồm 5 đến 30 ký tự chữ và số."); return;
        }
        code = code.toLowerCase(Locale.ROOT);
        synchronized (player) {
            if (player.isUseMaBaoVe) {
                Service.gI().sendThongBao(player, "Chức năng bảo vệ đã được bật"); return;
            }
            List<Item> bag = player.inventory.itemsBag;
            List<Item> before = new ArrayList<>(bag);
            long oldGold = player.inventory.gold;
            int oldGem = player.inventory.gem, oldRuby = player.inventory.ruby;
            long oldGoldLimit = player.inventory.goldLimit;
            List<Item> boxBefore = new ArrayList<>(player.inventory.itemsBox);
            boolean oldTennis = player.haveTennisSpaceShip;
            var oldEgg = player.mabuEgg;
            List<Item> immediateRewards = new ArrayList<>();
            StringBuilder text = new StringBuilder("Bạn nhận được\n");
            boolean committed = false;
            try (Connection con = openConnection()) {
                con.setAutoCommit(false);
                try {
                    // Lock the code row for both global and per-player redemption checks.
                    try (var query = con.prepareStatement("SELECT * FROM gift_codes WHERE code = ? LIMIT 1 FOR UPDATE")) {
                        query.setString(1, code);
                        try (var row = query.executeQuery()) {
                            if (!row.next() || row.getInt("status") != 0
                                    || row.getTimestamp("expires_at") != null
                                    && row.getTimestamp("expires_at").getTime() <= System.currentTimeMillis()) {
                                Service.gI().sendThongBaoOK(player, "Mã quà tặng không tồn tại, đã dùng hoặc đã hết hạn"); return;
                            }
                            long id = row.getLong("id"); int type = row.getInt("type");
                            if (type != 0 && type != 1) throw new SQLException("Invalid gift code type");
                            try (var used = con.prepareStatement("SELECT 1 FROM gift_code_histories WHERE player_id = ? AND gift_code_id = ? LIMIT 1")) {
                                used.setLong(1, player.id); used.setLong(2, id);
                                try (var history = used.executeQuery()) {
                                    if (history.next()) { Service.gI().sendThongBaoOK(player, "Mỗi người chỉ được sử dụng 1 lần"); return; }
                                }
                            }
                            if (row.getBoolean("active") && (player.getSession() == null || !player.getSession().actived)) {
                                Service.gI().sendThongBao(player, "Cần kích hoạt tài khoản để nhận mã quà tặng này"); return;
                            }
                            List<Item> rewards = new ArrayList<>();
                            String json = row.getString("items");
                            JSONArray specs = new JSONArray(json == null ? "[]" : json);
                            for (int i = 0; i < specs.length(); i++) {
                                JSONObject spec = specs.getJSONObject(i);
                                int template = spec.getInt("id"), quantity = spec.getInt("quantity");
                                if (template < 0 || template > Short.MAX_VALUE || quantity <= 0) throw new SQLException("Invalid gift item");
                                Item reward = ItemService.gI().createNewItem((short)template, quantity);
                                if (reward.template == null) throw new SQLException("Unknown gift item");
                                JSONArray options = spec.getJSONArray("options");
                                for (int j = 0; j < options.length(); j++) {
                                    JSONObject option = options.getJSONObject(j);
                                    ItemOption bonus = new ItemOption(option.getInt("id"), option.getInt("param"));
                                    if (bonus.optionTemplate == null) throw new SQLException("Unknown gift option");
                                    reward.itemOptions.add(bonus);
                                }
                                int behavior = reward.template.behaviorId();
                                if (java.util.Set.of(453, 517, 518, 568, 988).contains(behavior)) immediateRewards.add(reward);
                                else rewards.add(reward);
                                text.append(quantity).append(' ').append(reward.template.name).append('\n');
                            }
                            // Preserve addItemBag's activation semantics for permanent unlock rewards.
                            // Their state is rolled back with the code and saved in this same transaction.
                            for (Item reward : immediateRewards) {
                                if (!InventoryService.gI().addItemBag(player, reward, 0)) return;
                            }
                            long gold = row.getLong("gold"); int gem = row.getInt("gem"), ruby = row.getInt("ruby");
                            if (!InventoryService.gI().exchangeRewards(player, null, rewards, gold, gem, ruby)) {
                                Service.gI().sendThongBaoOK(player, "Hành trang hoặc tiền tệ không đủ chỗ nhận toàn bộ quà"); return;
                            }
                            try (var history = con.prepareStatement("INSERT INTO gift_code_histories(player_id,gift_code_id,code,created_at) VALUES(?,?,?,CURRENT_TIMESTAMP)")) {
                                history.setLong(1, player.id); history.setLong(2, id); history.setString(3, code); history.executeUpdate();
                            }
                            if (type == 0) try (var update = con.prepareStatement("UPDATE gift_codes SET status=1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND status=0")) {
                                update.setLong(1, id);
                                if (update.executeUpdate() != 1) throw new SQLException("Gift code already used");
                            }
                            PlayerDAO.saveBag(con, player);
                            if (!immediateRewards.isEmpty()) PlayerDAO.saveGiftRewardState(con, player);
                            if (gold > 0) text.append(gold).append(" vàng\n");
                            if (gem > 0) text.append(gem).append(" ngọc xanh\n");
                            if (ruby > 0) text.append(ruby).append(" hồng ngọc\n");
                        }
                    }
                    con.commit(); committed = true;
                } finally {
                    if (!committed) con.rollback();
                }
            } catch (Exception error) {
                Log.error(GiftService.class, error);
            } finally {
                if (!committed) {
                    synchronized (bag) { bag.clear(); bag.addAll(before); }
                    player.inventory.gold = oldGold; player.inventory.gem = oldGem; player.inventory.ruby = oldRuby;
                    player.inventory.goldLimit = oldGoldLimit;
                    player.inventory.itemsBox.clear(); player.inventory.itemsBox.addAll(boxBefore);
                    player.haveTennisSpaceShip = oldTennis; player.mabuEgg = oldEgg;
                }
            }
            // A client refresh failure must never roll back an already committed claim.
            if (committed) try {
                Service.gI().sendMoney(player); InventoryService.gI().sendItemBags(player);
                if (!immediateRewards.isEmpty()) InventoryService.gI().sendItemBox(player);
                Service.gI().sendThongBaoOK(player, text.toString());
            } catch (RuntimeException error) { Log.error(GiftService.class, error); }
        }
    }
}
