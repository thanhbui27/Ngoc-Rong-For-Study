package nro.manager;

import nro.jdbc.DBService;
import nro.jdbc.daos.PlayerDAO;
import nro.models.kigui.KiGuiItem;
import nro.models.kigui.KiGuiShop;
import nro.models.item.ItemOption;
import nro.models.player.Player;
import nro.services.ItemService;
import nro.utils.Log;
import org.json.simple.JSONArray;
import org.json.simple.JSONValue;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class KiGuiManager {
    private static final KiGuiManager INSTANCE = new KiGuiManager();
    public static KiGuiManager getInstance() { return INSTANCE; }

    public void load() {
        try (Connection con = DBService.gI().getConnectionForGame()) {
            load(con, KiGuiShop.getInstance());
        } catch (Exception error) { throw new IllegalStateException("Cannot load consignment inventory", error); }
    }

    public void load(Connection con, KiGuiShop shop) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM consignment_shop ORDER BY id");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                KiGuiItem item = ItemService.gI().createNewConsignmentItem(rs.getShort("item_id"), rs.getInt("quantity"));
                item.setConsignID(rs.getInt("id"));
                item.setConsignorID(rs.getLong("consignor_id")); item.setTab(rs.getByte("tab"));
                item.setPriceGold(rs.getInt("gold")); item.setPriceGem(rs.getInt("gem"));
                item.setUpTop(rs.getBoolean("up_top")); item.setSold(rs.getInt("sold"));
                item.setTimeConsign(rs.getLong("time_consign")); item.createTime = rs.getLong("item_create_time");
                item.setConsignName(rs.getString("consignor_name")); item.setSuKien(rs.getBoolean("su_kien"));
                JSONArray options = (JSONArray) JSONValue.parse(rs.getString("item_options"));
                for (Object value : options) {
                    JSONArray option = (JSONArray) value;
                    item.itemOptions.add(new ItemOption(((Number) option.get(0)).intValue(), ((Number) option.get(1)).intValue()));
                }
                shop.addItem(item);
            }
        }
    }

    public void saveChange(Player player, KiGuiItem before, KiGuiItem after) throws SQLException {
        Connection con = DBService.gI().getConnectionForSaveHistory();
        try { saveChange(con, player, before, after); }
        finally {
            // A pool-release failure after commit must not roll memory back to an unsold listing.
            try { con.close(); } catch (SQLException error) { Log.error(KiGuiManager.class, error); }
        }
    }

    /** The listing and the acting player's inventory/currency commit together. */
    public void saveChange(Connection con, Player player, KiGuiItem before, KiGuiItem after) throws SQLException {
        con.setAutoCommit(false);
        try {
            if (!player.loaded) throw new SQLException("Consignment participant is not loaded");
            if (before == null) {
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO consignment_shop "
                        + "(consignor_id,tab,item_id,gold,gem,quantity,item_options,up_top,sold,time_consign,consignor_name,su_kien,item_create_time,id) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
                    bind(ps, after); ps.executeUpdate();
                }
            } else if (after == null) {
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM consignment_shop WHERE id=? AND consignor_id=? AND sold=?")) {
                    ps.setInt(1, before.getConsignID()); ps.setLong(2, before.getConsignorID()); ps.setInt(3, before.getSold());
                    if (ps.executeUpdate() != 1) throw new SQLException("Consignment already changed");
                }
            } else {
                try (PreparedStatement ps = con.prepareStatement("UPDATE consignment_shop SET consignor_id=?,tab=?,item_id=?,gold=?,gem=?,"
                        + "quantity=?,item_options=?,up_top=?,sold=?,time_consign=?,consignor_name=?,su_kien=?,item_create_time=? "
                        + "WHERE id=? AND sold=?")) {
                    bind(ps, after); ps.setInt(15, before.getSold());
                    if (ps.executeUpdate() != 1) throw new SQLException("Consignment already changed");
                }
            }
            PlayerDAO.saveBag(con, player);
            con.commit();
        } catch (Exception error) {
            con.rollback();
            if (error instanceof SQLException sql) throw sql;
            throw new SQLException("Cannot save consignment", error);
        }
    }

    private void bind(PreparedStatement ps, KiGuiItem item) throws SQLException {
        JSONArray options = new JSONArray();
        for (ItemOption io : item.itemOptions) {
            JSONArray option = new JSONArray(); option.add(io.optionTemplate.id); option.add(io.param); options.add(option);
        }
        ps.setLong(1, item.getConsignorID()); ps.setInt(2, item.getTab()); ps.setShort(3, item.template.id);
        ps.setInt(4, item.getPriceGold()); ps.setInt(5, item.getPriceGem()); ps.setInt(6, item.quantity);
        ps.setString(7, options.toJSONString()); ps.setBoolean(8, item.isUpTop()); ps.setInt(9, item.getSold());
        ps.setLong(10, item.getTimeConsign()); ps.setString(11, item.getConsignName()); ps.setBoolean(12, item.isSuKien());
        ps.setLong(13, item.createTime); ps.setInt(14, item.getConsignID());
    }

    public void close() {
        // Every mutation is already durable. Do not delete or re-number listings on shutdown.
    }
}
