package nro.services.func;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import nro.consts.*;
import nro.dialog.MenuDialog;
import nro.dialog.MenuRunable;
import nro.event.Event;
import nro.lib.RandomCollection;
import nro.manager.MiniPetManager;
import nro.manager.NamekBallManager;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.item.MinipetTemplate;
import nro.models.map.*;
import nro.models.map.dungeon.zones.ZSnakeRoad;
import nro.models.map.war.NamekBallWar;
import nro.models.player.Inventory;
import nro.models.player.MiniPet;
import nro.models.player.Player;
import nro.models.player.IDMark;
import nro.models.skill.Skill;
import nro.server.Manager;
import nro.server.io.Message;
import nro.server.io.Session;
import nro.services.*;
import nro.utils.Log;
import nro.utils.SkillUtil;
import nro.utils.TimeUtil;
import nro.utils.Util;
import org.apache.log4j.Logger;

import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import nro.jdbc.DBService;
import nro.jdbc.daos.PlayerDAO;
import nro.models.Part;
import nro.models.PartManager;
import nro.models.boss.Boss;
import nro.models.boss.BossFactory;
import nro.models.boss.BossManager;
import static nro.models.boss.BossManager.BOSSES_IN_GAME;
import nro.models.boss.td.TuanLocEvent;

/**
 * @author 💖 YTB ThanhBN 💖
 *
 */
public class UseItem {

    private static final int ITEM_BOX_TO_BODY_OR_BAG = 0;
    private static final int ITEM_BAG_TO_BOX = 1;
    private static final int ITEM_BODY_TO_BOX = 3;
    private static final int ITEM_BAG_TO_BODY = 4;
    private static final int ITEM_BODY_TO_BAG = 5;
    private static final int ITEM_BAG_TO_PET_BODY = 6;
    private static final int ITEM_BODY_PET_TO_BAG = 7;

    private static final byte DO_USE_ITEM = 0;
    private static final byte DO_THROW_ITEM = 1;
    private static final byte ACCEPT_THROW_ITEM = 2;
    private static final byte ACCEPT_USE_ITEM = 3;

    private static UseItem instance;
    private static final Logger logger = Logger.getLogger(UseItem.class);
    private final Object bellClaimLock = new Object();

    private UseItem() {

    }

    public static UseItem gI() {
        if (instance == null) {
            instance = new UseItem();
        }
        return instance;
    }

    public void getItem(Session session, Message msg) {
        Player player = session.player;
        TransactionService.gI().cancelTrade(player);
        try {
            int type = msg.reader().readByte();
            int index = msg.reader().readByte();
            switch (type) {
                case ITEM_BOX_TO_BODY_OR_BAG:
                    InventoryService.gI().itemBoxToBodyOrBag(player, index);
                    break;
                case ITEM_BAG_TO_BOX:
                    InventoryService.gI().itemBagToBox(player, index);
                    break;
                case ITEM_BODY_TO_BOX:
                    InventoryService.gI().itemBodyToBox(player, index);
                    break;
                case ITEM_BAG_TO_BODY:
                    InventoryService.gI().itemBagToBody(player, index);
                    break;
                case ITEM_BODY_TO_BAG:
                    InventoryService.gI().itemBodyToBag(player, index);
                    break;
                case ITEM_BAG_TO_PET_BODY:
                    InventoryService.gI().itemBagToPetBody(player, index);
                    break;
                case ITEM_BODY_PET_TO_BAG:
                    InventoryService.gI().itemPetBodyToBag(player, index);
                    break;
            }
            player.setClothes.setup();
            if (player.pet != null) {
                player.pet.setClothes.setup();
            }
            player.setClanMember();
            PlayerService.gI().sendPetFollow(player);
            Service.getInstance().point(player);
        } catch (Exception e) {
            Log.error(UseItem.class, e);

        }
    }

    public void doItem(Player player, Message _msg) {
        if (player == null || player.inventory == null) return;
        TransactionService.gI().cancelTrade(player);
        synchronized (player) {
            Message msg;
            try {
                byte type = _msg.reader().readByte();
                int where = _msg.reader().readByte();
                int index = _msg.reader().readByte();

                if (player.isUseMaBaoVe) {
                    player.iDMark.setPendingItemUse(null); player.iDMark.setPendingItemThrow(null); return;
                }
                switch (type) {
                    case DO_USE_ITEM:
                        player.iDMark.setPendingItemUse(null);
                        if (player != null && player.inventory != null) {
                            if (index != -1) {
                                if (index >= 0 && index < player.inventory.itemsBag.size()) {
                                    Item item = player.inventory.itemsBag.get(index);
                                    if (item.isNotNullItem() && item.quantity > 0) {
                                        if (item.template.type == 21) {
                                            InventoryService.gI().itemBagToBody(player, index);
                                            break;
                                        }
                                        if (item.template.type == 22) {
                                            player.iDMark.setPendingItemUse(new IDMark.ItemConfirmation(where, index, item, ItemService.gI().copyItem(item)));
                                            msg = new Message(-43);
                                            msg.writer().writeByte(type);
                                            msg.writer().writeByte(where);
                                            msg.writer().writeByte(index);
                                            msg.writer().writeUTF("Bạn có muốn dùng "
                                                    + player.inventory.itemsBag.get(index).template.name + "?");
                                            player.sendMessage(msg);
                                            msg.cleanup();
                                        } else if (item.template.type == 7) {
                                            player.iDMark.setPendingItemUse(new IDMark.ItemConfirmation(where, index, item, ItemService.gI().copyItem(item)));
                                            msg = new Message(-43);
                                            msg.writer().writeByte(type);
                                            msg.writer().writeByte(where);
                                            msg.writer().writeByte(index);
                                            msg.writer().writeUTF("Bạn chắc chắn học "
                                                    + player.inventory.itemsBag.get(index).template.name + "?");
                                            player.sendMessage(msg);
                                        } else if (player.isVersionAbove(220) && item.template.type == 23
                                                || item.template.type == 24 || item.template.type == 11
                                                || item.template.type == 17
                                                || item.template.type == 35) {
                                            InventoryService.gI().itemBagToBody(player, index);
                                        } else if (item.template.behaviorId() == 401) {
                                            player.iDMark.setPendingItemUse(new IDMark.ItemConfirmation(where, index, item, ItemService.gI().copyItem(item)));
                                            msg = new Message(-43);
                                            msg.writer().writeByte(type);
                                            msg.writer().writeByte(where);
                                            msg.writer().writeByte(index);
                                            msg.writer().writeUTF(
                                                    "Sau khi đổi đệ sẽ mất toàn bộ trang bị trên người đệ tử nếu chưa tháo");
                                            player.sendMessage(msg);
                                        } else if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, ConstItem.BINH_HUT_NANG_LUONG)) {
                                            int kilis = PetService.gI().getBottleKilis(item);
                                            if (kilis < PetService.KILIS_TARGET) {
                                                Service.getInstance().sendThongBao(player,
                                                        "Bình hút năng lượng chưa đầy (" + kilis + "/" + PetService.KILIS_TARGET + " Kilis)");
                                            } else {
                                                player.iDMark.setPendingItemUse(new IDMark.ItemConfirmation(where, index, item, ItemService.gI().copyItem(item)));
                                                msg = new Message(-43);
                                                msg.writer().writeByte(type);
                                                msg.writer().writeByte(where);
                                                msg.writer().writeByte(index);
                                                msg.writer().writeUTF(
                                                        "Dùng Bình hút năng lượng (3.000 Kilis) để đổi đệ tử mới (Uub/Kid Jiren/Kid Beer)? Hãy tháo hết trang bị của đệ tử trước khi đổi.");
                                                player.sendMessage(msg);
                                                msg.cleanup();
                                            }
                                        } else if (nro.models.item.ItemIdAliases.sameLegacy(item.template.id, ConstItem.DOI_DE_TU_2)) {
                                            player.iDMark.setPendingItemUse(new IDMark.ItemConfirmation(where, index, item, ItemService.gI().copyItem(item)));
                                            msg = new Message(-43);
                                            msg.writer().writeByte(type);
                                            msg.writer().writeByte(where);
                                            msg.writer().writeByte(index);
                                            msg.writer().writeUTF(
                                                    "Đổi lại đệ tử thế hệ mới (kỹ năng sẽ về cấp 1)? Hãy tháo hết trang bị trên người đệ tử trước khi đổi.");
                                            player.sendMessage(msg);
                                            msg.cleanup();
                                        } else if (item.template.type == 18) {
                                            InventoryService.gI().itemBagToBody(player, index);
                                        } else if (item.template.type == 72) {
                                            InventoryService.gI().itemBagToBody(player, index);
                                        } else {
                                            useItem(player, item, index);
                                        }
                                    }
                                }
                            } else {
                                InventoryService.gI().eatPea(player);
                            }
                        }
                        break;
                    case DO_THROW_ITEM:
                        player.iDMark.setPendingItemThrow(null);
                        if (player.zone == null) return;
                        if (!(player.zone.map.mapId == 21 || player.zone.map.mapId == 22 || player.zone.map.mapId == 23)) {
                            Item item = null;
                            if (where == 0) {
                                if (index >= 0 && index < player.inventory.itemsBody.size()) {
                                    item = player.inventory.itemsBody.get(index);
                                }
                            } else {
                                if (index >= 0 && index < player.inventory.itemsBag.size()) {
                                    item = player.inventory.itemsBag.get(index);
                                }
                            }
                            if (item != null && item.isNotNullItem() && item.quantity > 0) {
                                player.iDMark.setPendingItemThrow(new IDMark.ItemConfirmation(where, index, item, ItemService.gI().copyItem(item)));
                                msg = new Message(-43);
                                msg.writer().writeByte(type);
                                msg.writer().writeByte(where);
                                msg.writer().writeByte(index);
                                msg.writer().writeUTF("Bạn chắc chắn muốn vứt " + item.template.name + "?");
                                player.sendMessage(msg);
                            }
                        } else {
                            Service.getInstance().sendThongBao(player, "Không thể thực hiện");
                        }
                        break;
                    case ACCEPT_THROW_ITEM:
                        if (player.isUseMaBaoVe) {
                            Service.getInstance().sendThongBao(player,
                                    "Chức năng bảo vệ đã được bật. Bạn vui lòng kiểm tra lại");
                            return;
                        }
                        IDMark.ItemConfirmation throwing = player.iDMark.getPendingItemThrow();
                        player.iDMark.setPendingItemThrow(null);
                        List<Item> source = where == 0 ? player.inventory.itemsBody : player.inventory.itemsBag;
                        if (player.zone == null || player.zone.map.mapId >= 21 && player.zone.map.mapId <= 23
                                || !confirmedItem(source, throwing, where, index)) return;
                        InventoryService.gI().throwItem(player, where, index);
                        break;
                    case ACCEPT_USE_ITEM:
                        IDMark.ItemConfirmation using = player.iDMark.getPendingItemUse();
                        player.iDMark.setPendingItemUse(null);
                        if (!confirmedItem(player.inventory.itemsBag, using, where, index)) return;
                        if (index >= 0 && index < player.inventory.itemsBag.size()) {
                            Item item = player.inventory.itemsBag.get(index);
                            if (item.isNotNullItem()) {
                                useItem(player, item, index);
                            }
                        }
                        break;
                }
            } catch (Exception e) {
                Log.error(UseItem.class, e);
            }
        }
    }

    private boolean confirmedItem(List<Item> items, IDMark.ItemConfirmation confirmation, int where, int index) {
        return confirmation != null && confirmation.where() == where && confirmation.index() == index
                && index >= 0 && index < items.size() && items.get(index) == confirmation.item()
                && confirmation.item().quantity > 0 && InventoryService.gI().sameItem(confirmation.item(), confirmation.snapshot());
    }

    public void useSatellite(Player player, Item item) {
        if (!canOpen(player, item)) return;
        Satellite satellite = null;
        if (player.zone != null) {
            int count = player.zone.getSatellites().size();
            if (count < 3) {
                switch (nro.models.item.ItemIdAliases.behaviorId(item.template.id)) {
                    case ConstItem.VE_TINH_TRI_LUC:
                        satellite = new SatelliteMP(player.zone, ConstItem.VE_TINH_TRI_LUC, player.location.x,
                                player.location.y, player);
                        break;

                    case ConstItem.VE_TINH_TRI_TUE:
                        satellite = new SatelliteExp(player.zone, ConstItem.VE_TINH_TRI_TUE, player.location.x,
                                player.location.y, player);
                        break;

                    case ConstItem.VE_TINH_PHONG_THU:
                        satellite = new SatelliteDefense(player.zone, ConstItem.VE_TINH_PHONG_THU, player.location.x,
                                player.location.y, player);
                        break;

                    case ConstItem.VE_TINH_SINH_LUC:
                        satellite = new SatelliteHP(player.zone, ConstItem.VE_TINH_SINH_LUC, player.location.x,
                                player.location.y, player);
                        break;
                }
                if (satellite != null) {
                    InventoryService.gI().subQuantityItemsBag(player, item, 1);
                    Service.getInstance().dropItemMapForMe(player, satellite);
                    Service.getInstance().dropItemMap(player.zone, satellite);
                }
            } else {
                Service.getInstance().sendThongBaoOK(player,
                        "Số lượng vệ tinh có thể đặt trong khu vực đã đạt mức tối đa.");
            }
        }
    }

    private void useItem(Player pl, Item item, int indexBag) {
        if (item == null || !item.isNotNullItem() || item.quantity <= 0 || !pl.inventory.itemsBag.contains(item)) return;
        if (pl.isUseMaBaoVe) {
            Service.getInstance().sendThongBao(pl, "Chức năng bảo vệ đã được bật. Bạn vui lòng kiểm tra lại");
            return;
        }
        // Current costume IDs can collide with old consumable constants (e.g.
        // Goku 2020 / capsule 20-10). Equip before either legacy event dispatch.
        if (item.template.type == 5) {
            InventoryService.gI().itemBagToBody(pl, indexBag);
            return;
        }
        if (Event.isEvent() && Event.getInstance().useItem(pl, item)) {
            return;
        }
        if (item.template.strRequire <= pl.nPoint.power) {
            if (item.template.behaviorId() == ConstItem.RUONG_SAO_PHA_LE) {
                if (CrystalStarService.grant(pl, item, List.of(CrystalStarService.chestReward())))
                    InventoryService.gI().sendItemBags(pl);
                return;
            }
            if (LuckyGiftService.open(pl, item)) {
                return;
            }
            int type = item.getType();
            if (type == 6) {
                InventoryService.gI().eatPea(pl);
            } else if (type == 33) {
                RadaService.getInstance().useItemCard(pl, item);
            } else if (type == 22) {
                useSatellite(pl, item);
            } else if (type == 99) {
                if (item.template.behaviorId() == 1313) {
                    InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    Service.getInstance().point(pl);
                }
                if (item.template.behaviorId() == 1318) {
                    short[] listCaiTrang = { 1271, 1270 };
                    Item caiTrang = ItemService.gI()
                            .createLegacyItem(listCaiTrang[Util.nextInt(0, listCaiTrang.length - 1)]);
                    caiTrang.itemOptions.add(new ItemOption(50, Util.nextInt(7, 30)));
                    caiTrang.itemOptions.add(new ItemOption(77, Util.nextInt(7, 30)));
                    caiTrang.itemOptions.add(new ItemOption(103, Util.nextInt(7, 30)));
                    caiTrang.itemOptions.add(new ItemOption(5, Util.nextInt(1, 5)));
                    if (Util.isTrue(5, 100)) {
                        caiTrang.itemOptions.add(new ItemOption(93, Util.nextInt(10, 20)));
                    } else {
                        caiTrang.itemOptions.add(new ItemOption(93, Util.nextInt(1, 10)));
                    }
                    if (!grant(pl, item, List.of(caiTrang), 0, 0)) return;
                    InventoryService.gI().sendItemBags(pl);
                    Service.getInstance().sendThongBao(pl, "Bạn nhận được " + caiTrang.Name() + " từ " + item.Name());
                }
            } else {
                switch (nro.models.item.ItemIdAliases.behaviorId(item.template.id)) {
                    case ConstItem.GOI_10_RADA_DO_NGOC:
                        findNamekBall(pl, item);
                        break;
                    case 2052:
                        capsule8thang3(pl, item);
                        break;
                    case ConstItem.CAPSULE_THOI_TRANG_30_NGAY:
                        capsuleThoiTrang(pl, item);
                        break;
                    case 2084:
                        if (pl.pet != null) {
                            if (pl.pet.playerSkill.skills.get(1).skillId != -1) {
                                pl.pet.openSkill2();
                                Service.getInstance().sendThongBao(pl,
                                        "Thay thành công chiêu 2 đệ tử!");
                            } else {
                                Service.getInstance().sendThongBao(pl,
                                        "Ít nhất đệ tử ngươi phải có chiêu 2 chứ!");
                                return;
                            }
                        } else {
                            Service.getInstance().sendThongBao(pl, "Ngươi làm gì có đệ tử?");
                            return;
                        }
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                        InventoryService.gI().sendItemBags(pl);
                        break;
                    case 2085:
                        if (pl.pet != null) {
                            if (pl.pet.playerSkill.skills.get(2).skillId != -1) {
                                pl.pet.openSkill3();
                                Service.getInstance().sendThongBao(pl,
                                        "Thay thành công chiêu 3 đệ tử!");
                            } else {
                                Service.getInstance().sendThongBao(pl,
                                        "Ít nhất đệ tử ngươi phải có chiêu 3 chứ!");

                                return;
                            }
                        } else {
                            Service.getInstance().sendThongBao(pl, "Ngươi làm gì có đệ tử?");
                            return;
                        }
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                        InventoryService.gI().sendItemBags(pl);
                        break;
                    case 2086:
                        if (pl.pet != null) {
                            if (pl.pet.playerSkill.skills.get(3).skillId != -1) {
                                pl.pet.openSkill4();
                                Service.getInstance().sendThongBao(pl,
                                        "Thay thành công chiêu 4 đệ tử!");
                            } else {
                                Service.getInstance().sendThongBao(pl,
                                        "Ít nhất đệ tử ngươi phải có chiêu 4 chứ!");

                                return;
                            }
                        } else {
                            Service.getInstance().sendThongBao(pl, "Ngươi làm gì có đệ tử?");
                            return;
                        }
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                        InventoryService.gI().sendItemBags(pl);
                        break;
                    case 2039:
                        openboxsukien(pl, item, ConstEvent.SU_KIEN_TET);
                        break;
                    //////
                    case 1312: // hộp quà tân thủ
                        hopQuaTanThu(pl, item);
                        break;
                    ////
                    case 570:
                        openWoodChest(pl, item);
                        break;
                    case 648:
                        openboxsukien(pl, item, 3);
                        break;
                    case 2135:
                        hopquatrungthu(pl, 1, item);
                        break;
                    case 2149:
                        hopquanoel(pl, 1, item);
                        break;
                    case 2144:
                        // Service.gI().sendThongBao(pl, "Chức năng tạm đóng");
                        Skill skill;
                        for (int i = 0; i < pl.playerSkill.skills.size(); i++) {
                            skill = pl.playerSkill.skills.get(i);
                            skill.lastTimeUseThisSkill = System.currentTimeMillis()
                                    - (long) skill.coolDown;
                        }
                        Service.getInstance().sendTimeSkill(pl);
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                        break;
                    case 2150:
                        Chuong(pl, item);
                        break;
                    case 2139:
                        hopquaHalloween(pl, 1, item);
                        break;
                    case 2024:
                        // hopQuaTanThu(pl, item);
                        break;
                    case 992:
                        nhanthoikhong(pl, item);
                        break;
                    case 2023:
                        // Input.gI().createFormTangRuby(pl);
                        break;
                    case 2006: // phiếu cải trang hải tặc
                    case 2007: // phiếu cải trang hải tặc
                    case 2008: // phiếu cải trang hải tặc
                        openPhieuCaiTrangHaiTac(pl, item);
                        break;
                    case 2012: // Hop Qua Kich Hoat
                        openboxsukien(pl, item, 1);
                        break;
                    case 2020: // phiếu cải trang 20/10
                        openbox2010(pl, item);
                        break;
                    case 2021:
                        openboxsukien(pl, item, 2);
                        break;
                    case 211: // nho tím
                    case 212: // nho xanh
                        eatGrapes(pl, item);
                        break;
                    case 380: // cskb
                        openCSKB(pl, item);
                        break;
                    case 381: // cuồng nộ
                    case 382: // bổ huyết
                    case 383: // bổ khí
                    case 384: // giáp xên
                    case 385: // ẩn danh
                    case 379: // máy dò
                    case 663: // bánh pudding
                    case 664: // xúc xíc
                    case 665: // kem dâu
                    case 666: // mì ly
                    case 667: // sushi
                    case ConstItem.BANH_CHUNG_CHIN:
                    case ConstItem.BANH_TET_CHIN:
                    case ConstItem.CUONG_NO_2:
                    case ConstItem.BO_HUYET_2:
                    case ConstItem.GIAP_XEN_BO_HUNG_2:
                    case ConstItem.BO_KHI_2:
                    case ConstItem.AN_DANH_2:
                        useItemTime(pl, item);
                        break;
                    case 521: // tdlt
                        useTDLT(pl, item);
                        break;
                    case 454: // bông tai
                        usePorata(pl);
                        break;
                    case 921: // bông tai
                        usePorata2(pl);
                        break;
                    case 1280: // bông tai
                        // NpcService.gI().createMenuConMeo(pl, ConstNpc.HOP_QUA_THAN_LINH, 9840,
                        // "Đây là hộp quà để giúp các chiến binh trải nghiệm game một cách tốt hơn, Hộp
                        // quà này chỉ có hiệu lực tại phiên bản Open Test và open sẽ được xóa.",
                        // "Trái đất", "Namek", "Xayda");
                        break;
                    case 193: // gói 10 viên capsule
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    case 194: // capsule đặc biệt
                        openCapsuleUI(pl);
                        break;
                    case 2126: // rada dò boss
                        showListBoss1(pl, item);
                        // Service.getInstance().sendThongBao(pl, "Chức năng tạm đóng để đua top nhiệm
                        // vụ");
                        break;
                    case 401: // đổi đệ tử
                        changePet(pl, item);
                        break;
                    case ConstItem.BINH_HUT_NANG_LUONG:
                        PetService.gI().exchangeToGen2Pet(pl, item);
                        break;
                    case ConstItem.DOI_DE_TU_2:
                        PetService.gI().rerollGen2Pet(pl, item);
                        break;
                    case 402: // sách nâng chiêu 1 đệ tử
                    case 403: // sách nâng chiêu 2 đệ tử
                    case 404: // sách nâng chiêu 3 đệ tử
                    case 759: // sách nâng chiêu 4 đệ tử
                        upSkillPet(pl, item);
                        break;
                    case ConstItem.CAPSULE_TET_2022:
                        // openCapsuleTet2022(pl, item);
                        break;
                    case 1400: // đổi đệ tử
                        changePetBuLo(pl, item);
                        break;
                    case 1401: // đổi đệ tử
                        changePetCellBao(pl, item);
                        break;
                    case 3000:
                    case 3001:
                    case 3002:
                    case 3003:
                    case 3004:
                        Service.gI().sendThongBao(pl, "Túi mù chưa thể mở, phần thưởng đang được cập nhật");
                        break;
                    default:
                        switch (item.template.type) {
                            case 7: // sách học, nâng skill
                                learnSkill(pl, item);
                                break;
                            case 12: // ngọc rồng các loại
                                Service.getInstance().sendThongBaoOK(pl, "Bảo trì tính năng.");
                                // controllerCallRongThan(pl, item);
                                break;
                            case 11: // item flag bag
                                useItemChangeFlagBag(pl, item);
                                break;
                            case 39:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                break;
                        }
                }
            }
            InventoryService.gI().sendItemBags(pl);
        } else {
            Service.getInstance().sendThongBaoOK(pl, "Sức mạnh không đủ yêu cầu");
        }
    }

    private boolean canOpen(Player player, Item gift) {
        return gift != null && gift.isNotNullItem() && gift.quantity > 0 && !player.isUseMaBaoVe
                && player.inventory.itemsBag.contains(gift);
    }

    private boolean grant(Player player, Item gift, List<Item> rewards, long gold, int ruby) {
        if (!canOpen(player, gift)) return false;
        if (InventoryService.gI().exchangeRewards(player, gift, rewards, gold, 0, ruby)) return true;
        Service.gI().sendThongBao(player, "Không đủ chỗ nhận toàn bộ quà hoặc vật phẩm không còn trong túi");
        return false;
    }

    private void findNamekBall(Player pl, Item item) {
        List<Integer> usedMaps = new ArrayList<>(); // Danh sách các Map đã sử dụng
        int randomtoado = 0;

        List<NamekBall> balls = NamekBallManager.gI().getList();
        StringBuffer sb = new StringBuffer();
        for (NamekBall namekBall : balls) {
            Map m = namekBall.zone.map;
            int z = namekBall.zone.zoneId;
            if (pl.zone.map.mapId == m.mapId) {
                if (pl.zone.zoneId == z) {
                    sb.append(namekBall.getIndex() + 1).append(" Sao: " + "(" + Util.nextInt(80, 200) + "m) ")
                            .append(namekBall.getHolderName() == null ? "" : namekBall.getHolderName())
                            .append("đây" + "\n");
                } else {
                    sb.append(namekBall.getIndex() + 1).append(" Sao: " + "(" + Util.nextInt(80, 200) + "m) ")
                            .append(namekBall.getHolderName() == null ? "" : namekBall.getHolderName())
                            .append("đây kv " + z + "\n");
                }
            } else {
                sb.append(namekBall.getIndex() + 1).append(" Sao: " + "(" + Util.nextInt(80, 200) + "m) ")
                        .append(m.mapName).append(namekBall.getHolderName() == null ? "" : namekBall.getHolderName())
                        .append("\n");
            }
        }
        final int star = Util.nextInt(0, 6);
        final NamekBall ball = NamekBallManager.gI().findByIndex(star);
        final Inventory inventory = pl.inventory;
        MenuDialog menu = new MenuDialog(sb.toString(), new String[] { "Ok", "Đóng" }, new MenuRunable() {
            @Override
            public void run() {
                switch (getIndexSelected()) {
                    case 0:
                        break;
                    case 1:
                        break;
                }
                if (pl.isHoldNamecBall) {
                    NamekBallWar.gI().dropBall(pl);
                }
            }
        });
        menu.show(pl);
        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
        InventoryService.gI().sendItemBags(pl);
    }

    private void capsuleThoiTrang(Player pl, Item item) {
        if (canOpen(pl, item)) {
            Item it = ItemService.gI().createLegacyItem(
                    (short) Util.nextInt(ConstItem.CAI_TRANG_GOKU_THOI_TRANG, ConstItem.CAI_TRANG_CA_DIC_THOI_TRANG));
            it.itemOptions.add(new ItemOption(50, 30));
            it.itemOptions.add(new ItemOption(77, 30));
            it.itemOptions.add(new ItemOption(103, 30));
            it.itemOptions.add(new ItemOption(106, 0));
            if (!grant(pl, item, List.of(it), 0, 0)) return;
            InventoryService.gI().sendItemBags(pl);
            short icon1 = item.template.iconID;
            short icon2 = it.template.iconID;
            CombineServiceNew.gI().sendEffectOpenItem(pl, icon1, icon2);
        } else {
            Service.getInstance().sendThongBao(pl, "Hãy chừa 1 ô trống để mở.");
        }

    }

    private void openCapsuleTet2022(Player pl, Item item) {
        if (!canOpen(pl, item)) {
            Service.getInstance().sendThongBao(pl, "Hãy chừa 1 ô trống để mở.");
            return;
        }
        RandomCollection<Integer> rdItemID = new RandomCollection<>();
        rdItemID.add(1, ConstItem.PHAO_HOA);
        rdItemID.add(1, ConstItem.CAY_TRUC);
        rdItemID.add(1, ConstItem.NON_HO_VANG);
        if (pl.gender == 0) {
            rdItemID.add(1, ConstItem.NON_TRAU_MAY_MAN);
            rdItemID.add(1, ConstItem.NON_CHUOT_MAY_MAN);
        } else if (pl.gender == 1) {
            rdItemID.add(1, ConstItem.NON_TRAU_MAY_MAN_847);
            rdItemID.add(1, ConstItem.NON_CHUOT_MAY_MAN_755);
        } else {
            rdItemID.add(1, ConstItem.NON_TRAU_MAY_MAN_848);
            rdItemID.add(1, ConstItem.NON_CHUOT_MAY_MAN_756);
        }
        rdItemID.add(1, ConstItem.CAI_TRANG_HO_VANG);
        rdItemID.add(1, ConstItem.HO_MAP_VANG);
        // rdItemID.add(2, ConstItem.SAO_PHA_LE);
        // rdItemID.add(2, ConstItem.SAO_PHA_LE_442);
        // rdItemID.add(2, ConstItem.SAO_PHA_LE_443);
        // rdItemID.add(2, ConstItem.SAO_PHA_LE_444);
        // rdItemID.add(2, ConstItem.SAO_PHA_LE_445);
        // rdItemID.add(2, ConstItem.SAO_PHA_LE_446);
        // rdItemID.add(2, ConstItem.SAO_PHA_LE_447);
        rdItemID.add(2, ConstItem.DA_LUC_BAO);
        rdItemID.add(2, ConstItem.DA_SAPHIA);
        rdItemID.add(2, ConstItem.DA_TITAN);
        rdItemID.add(2, ConstItem.DA_THACH_ANH_TIM);
        rdItemID.add(2, ConstItem.DA_RUBY);
        rdItemID.add(3, ConstItem.VANG_190);
        int itemID = rdItemID.next();
        Item newItem = ItemService.gI().createLegacyItem((short) itemID);
        if (newItem.template.type == 9) {
            newItem.quantity = Util.nextInt(10, 50) * 1000000;
        } else if (newItem.template.type == 14 || newItem.template.type == 30) {
            newItem.quantity = 10;
        } else {
            switch (itemID) {
                case ConstItem.CAY_TRUC: {
                    RandomCollection<ItemOption> rdOption = new RandomCollection<>();
                    rdOption.add(2, new ItemOption(77, 15));// %hp
                    rdOption.add(2, new ItemOption(103, 15));// %hp
                    rdOption.add(1, new ItemOption(50, 15));// %hp
                    newItem.itemOptions.add(rdOption.next());
                }
                    break;

                case ConstItem.HO_MAP_VANG: {
                    newItem.itemOptions.add(new ItemOption(77, Util.nextInt(10, 20)));
                    newItem.itemOptions.add(new ItemOption(103, Util.nextInt(10, 20)));
                    newItem.itemOptions.add(new ItemOption(50, Util.nextInt(10, 20)));
                }
                    break;

                case ConstItem.NON_HO_VANG:
                case ConstItem.CAI_TRANG_HO_VANG:
                case ConstItem.NON_TRAU_MAY_MAN:
                case ConstItem.NON_TRAU_MAY_MAN_847:
                case ConstItem.NON_TRAU_MAY_MAN_848:
                case ConstItem.NON_CHUOT_MAY_MAN:
                case ConstItem.NON_CHUOT_MAY_MAN_755:
                case ConstItem.NON_CHUOT_MAY_MAN_756:
                    newItem.itemOptions.add(new ItemOption(77, 30));
                    newItem.itemOptions.add(new ItemOption(103, 30));
                    newItem.itemOptions.add(new ItemOption(50, 30));
                    break;
            }
            RandomCollection<Integer> rdDay = new RandomCollection<>();
            rdDay.add(6, 3);
            rdDay.add(3, 7);
            rdDay.add(1, 15);
            int day = rdDay.next();
            newItem.itemOptions.add(new ItemOption(93, day));
        }
        short icon1 = item.template.iconID;
        short icon2 = newItem.template.iconID;
        if (newItem.template.type == 9) {
            Service.getInstance().sendThongBao(pl,
                    "Bạn nhận được " + Util.numberToMoney(newItem.quantity) + " " + newItem.template.name);
        } else if (newItem.quantity == 1) {
            Service.getInstance().sendThongBao(pl, "Bạn nhận được " + newItem.template.name);
        } else {
            Service.getInstance().sendThongBao(pl, "Bạn nhận được x" + newItem.quantity + " " + newItem.template.name);
        }
        CombineServiceNew.gI().sendEffectOpenItem(pl, icon1, icon2);
        if (!grant(pl, item, List.of(newItem), 0, 0)) return;
        InventoryService.gI().sendItemBags(pl);
    }

    private int randClothes(int level) {
        return ConstItem.LIST_ITEM_CLOTHES[Util.nextInt(0, 2)][Util.nextInt(0, 4)][level - 1];
    }

    private void openWoodChest(Player pl, Item item) {
        if (item.quantity <= 0 || !pl.inventory.itemsBag.contains(item)) return;
        int param = item.itemOptions.stream().filter(io -> io.optionTemplate.id == 72).mapToInt(io -> io.param).findFirst().orElse(0);
        if (param < 1 || param > 11) return;
        if (System.currentTimeMillis() - item.createTime >= 86400000L) {
            List<Item> rewards = new ArrayList<>();
            List<String> descriptions = new ArrayList<>();
            int ruby = 0;
            Item itemReward = null;
            int gold = 0;
            int[] listItem = { 441, 442, 443, 444, 445, 446, 447, 220, 221, 222, 223, 224, 225 };
            int[] listClothesReward;
            int[] listItemReward;
            String text = "Bạn nhận được\n";
            if (param < 8) {
                gold = 100000 * param;
                listClothesReward = new int[] { randClothes(param) };
                listItemReward = Util.pickNRandInArr(listItem, 3);
            } else if (param < 10) {
                gold = 250000 * param;
                listClothesReward = new int[] { randClothes(param), randClothes(param) };
                listItemReward = Util.pickNRandInArr(listItem, 4);
            } else {
                gold = 500000 * param;
                listClothesReward = new int[] { randClothes(param), randClothes(param), randClothes(param) };
                listItemReward = Util.pickNRandInArr(listItem, 5);
                ruby = Util.nextInt(1, 5);
                descriptions.add(text + "|1| " + ruby + " Hồng Ngọc");
            }
            for (var i : listClothesReward) {
                itemReward = ItemService.gI().createLegacyItem((short) i);
                RewardService.gI().initBaseOptionClothes(itemReward.template.id, itemReward.template.type,
                        itemReward.itemOptions);
                RewardService.gI().initStarOption(itemReward, new RewardService.RatioStar[] {
                        new RewardService.RatioStar((byte) 1, 1, 2), new RewardService.RatioStar((byte) 2, 1, 3),
                        new RewardService.RatioStar((byte) 3, 1, 4), new RewardService.RatioStar((byte) 4, 1, 5), });
                rewards.add(itemReward);
                descriptions.add(text + itemReward.getInfoItem());
            }
            for (var i : listItemReward) {
                itemReward = ItemService.gI().createLegacyItem((short) i);
                RewardService.gI().initBaseOptionSaoPhaLe(itemReward);
                itemReward.quantity = Util.nextInt(1, 5);
                rewards.add(itemReward);
                descriptions.add(text + itemReward.getInfoItem());
            }
            if (param == 11) {
                itemReward = ItemService.gI().createLegacyItem((short) ConstItem.MANH_NHAN);
                itemReward.quantity = Util.nextInt(1, 3);
                rewards.add(itemReward);
                descriptions.add(text + itemReward.getInfoItem());
            }
            if (!grant(pl, item, rewards, gold, ruby)) return;
            pl.textRuongGo.clear(); pl.textRuongGo.addAll(descriptions);
            NpcService.gI().createMenuConMeo(pl, ConstNpc.RUONG_GO, -1,
                    "Bạn nhận được\n|1|+" + Util.numberToMoney(gold) + " vàng", "OK [" + pl.textRuongGo.size() + "]");
            InventoryService.gI().sendItemBags(pl);
            PlayerService.gI().sendInfoHpMpMoney(pl);
        } else {
            Service.getInstance().sendThongBao(pl, "Vì bạn quên không lấy chìa nên cần đợi 24h để bẻ khóa");
        }
    }

    private void useItemChangeFlagBag(Player player, Item item) {
        switch (nro.models.item.ItemIdAliases.behaviorId(item.template.id)) {
            case 865: // kiem Z
                if (!player.effectFlagBag.useKiemz) {
                    player.effectFlagBag.reset();
                    player.effectFlagBag.useKiemz = !player.effectFlagBag.useKiemz;
                } else {
                    player.effectFlagBag.reset();
                }
                break;
            case 994: // vỏ ốc
                break;
            case 995: // cây kem
                break;
            case 996: // cá heo
                break;
            case 997: // con diều
                break;
            case 998: // diều rồng
                if (!player.effectFlagBag.useDieuRong) {
                    player.effectFlagBag.reset();
                    player.effectFlagBag.useDieuRong = !player.effectFlagBag.useDieuRong;
                } else {
                    player.effectFlagBag.reset();
                }
                break;
            case 999: // mèo mun
                if (!player.effectFlagBag.useMeoMun) {
                    player.effectFlagBag.reset();
                    player.effectFlagBag.useMeoMun = !player.effectFlagBag.useMeoMun;
                } else {
                    player.effectFlagBag.reset();
                }
                break;
            case 1000: // xiên cá
                if (!player.effectFlagBag.useXienCa) {
                    player.effectFlagBag.reset();
                    player.effectFlagBag.useXienCa = !player.effectFlagBag.useXienCa;
                } else {
                    player.effectFlagBag.reset();
                }
                break;
            case 1001: // phóng heo
                if (!player.effectFlagBag.usePhongHeo) {
                    player.effectFlagBag.reset();
                    player.effectFlagBag.usePhongHeo = !player.effectFlagBag.usePhongHeo;
                } else {
                    player.effectFlagBag.reset();
                }
                break;
            case 954:
                if (!player.effectFlagBag.useHoaVang) {
                    player.effectFlagBag.reset();
                    player.effectFlagBag.useHoaVang = !player.effectFlagBag.useHoaVang;
                } else {
                    player.effectFlagBag.reset();
                }
                break;
            case 955:
                if (!player.effectFlagBag.useHoaHong) {
                    player.effectFlagBag.reset();
                    player.effectFlagBag.useHoaHong = !player.effectFlagBag.useHoaHong;
                } else {
                    player.effectFlagBag.reset();
                }
                break;
            case 852:
                if (!player.effectFlagBag.useGayTre) {
                    player.effectFlagBag.reset();
                    player.effectFlagBag.useGayTre = !player.effectFlagBag.useGayTre;
                } else {
                    player.effectFlagBag.reset();
                }
                break;
        }
        Service.getInstance().point(player);
        Service.getInstance().sendFlagBag(player);
    }

    private void changePet(Player player, Item item) {
        if (player.pet != null) {
            int gender = player.pet.gender + 1;
            if (gender > 2) {
                gender = 0;
            }
            PetService.gI().changeNormalPet(player, gender);
            InventoryService.gI().subQuantityItemsBag(player, item, 1);
        } else {
            Service.getInstance().sendThongBao(player, "Không thể thực hiện");
        }
    }

    private void changePetBuLo(Player player, Item item) {
        if (player.pet != null) {
            if (player.pet.isMabu) {
                int gender = player.pet.gender;
                PetService.gI().changeSuperPet(player, gender, 0);
                InventoryService.gI().subQuantityItemsBag(player, item, 1);
            } else {
                Service.getInstance().sendThongBao(player, "Yêu Cầu Có Đệ Tử Ma Bư");
            }
        } else {
            Service.getInstance().sendThongBao(player, "Không thể thực hiện");
        }
    }

    private void changePetCellBao(Player player, Item item) {
        if (player.pet != null) {
            if (player.pet.isMabu) {
                int gender = player.pet.gender;
                PetService.gI().changeSuperPet(player, gender, 1);
                InventoryService.gI().subQuantityItemsBag(player, item, 1);
            } else {
                Service.getInstance().sendThongBao(player, "Yêu Cầu Có Đệ Tử Ma Bư");
            }
        } else {
            Service.getInstance().sendThongBao(player, "Không thể thực hiện");
        }
    }

    private void showListBoss1(Player player, Item item) {
        final byte OPCODE_SHOW_BOSS_LIST = -96;

        Message msg = null;
        try {
            InventoryService.gI().subQuantityItemsBag(player, item, 1);

            msg = new Message(OPCODE_SHOW_BOSS_LIST);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Boss (SL: " + BossManager.BOSSES_IN_GAME.size() + ")");

            // Đếm số boss sống, không phải Yar
            long aliveBossCount = BossManager.BOSSES_IN_GAME.stream()
                    .filter(boss -> boss != null && !BossFactory.isYar((byte) boss.id))
                    .count();
            msg.writer().writeByte((int) aliveBossCount);

            for (Boss boss : BossManager.BOSSES_IN_GAME) {
                if (boss == null || BossFactory.isYar((byte) boss.id)) {
                    continue;
                }

                msg.writer().writeInt((int) boss.id);
                msg.writer().writeInt((int) boss.id); // Có thể bạn nên dùng id và model id khác nhau?
                msg.writer().writeShort(boss.getHead());

                if (player.isVersionAbove(220)) {
                    Part part = PartManager.getInstance().find(boss.getHead());
                    msg.writer().writeShort(part != null ? part.getIcon(0) : -1);
                }

                msg.writer().writeShort(boss.getBody());
                msg.writer().writeShort(boss.getLeg());
                msg.writer().writeUTF(boss.name);

                if (boss.zone != null && boss.zone.map != null) {
                    msg.writer().writeUTF("Sống");
                    msg.writer().writeUTF(
                            player.getSession().actived ? boss.zone.map.mapName + " (" + boss.zone.map.mapId + ")"
                                    : boss.zone.map.mapName + " (" + boss.zone.map.mapId + ") khu " + boss.zone.zoneId);
                } else {
                    msg.writer().writeUTF("Chết");
                    msg.writer().writeUTF("Chết rồi");
                }
            }

            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace(); // Hoặc Log.error(...)
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void nhanthoikhong(Player pl, Item it) {
        ChangeMapService.gI().goToPrimaryForest(pl);
    }

    private void recordEventOpen(Player player, String column, int points) {
        if (player.getSession() == null) return;
        try (Connection con = DBService.gI().getConnectionForSaveData();
                PreparedStatement ps = con.prepareStatement("UPDATE account SET " + column + " = " + column + " + ? WHERE id = ?")) {
            ps.setInt(1, points); ps.setInt(2, player.getSession().userId); ps.executeUpdate();
        } catch (Exception error) { Log.error(UseItem.class, error); }
    }

    public void hopquaHalloween(Player pl, int num, Item item) {
        if (num != 1) return;
        int[] ids = {2140, 2141, 1299, 1325};
        Item reward = ItemService.gI().createLegacyItem((short)ids[Util.nextInt(0, 3)]);
        reward.itemOptions.add(new ItemOption(50, Util.nextInt(5, 15)));
        reward.itemOptions.add(new ItemOption(77, Util.nextInt(5, 15)));
        reward.itemOptions.add(new ItemOption(103, Util.nextInt(5, 15)));
        if (Math.random() >= 0.01) reward.itemOptions.add(new ItemOption(93, Util.nextInt(1, 3)));
        if (!grant(pl, item, List.of(reward), 0, 0)) return;
        recordEventOpen(pl, "TopQuaHalloween", 1);
        InventoryService.gI().sendItemBags(pl);
        CombineServiceNew.gI().sendEffectOpenItem(pl, item.template.iconID, (short)11740);
    }

    public void hopquatrungthu(Player pl, int num, Item item) {
        if (num != 1) return;
        Item reward = ItemService.gI().createLegacyItem((short)2136);
        if (Math.random() >= 0.01) reward.itemOptions.add(new ItemOption(93, Util.nextInt(1, 10)));
        reward.itemOptions.add(new ItemOption(84, 0));
        reward.itemOptions.add(new ItemOption(50, Util.nextInt(5, 15)));
        reward.itemOptions.add(new ItemOption(77, Util.nextInt(5, 15)));
        reward.itemOptions.add(new ItemOption(103, Util.nextInt(5, 15)));
        if (!grant(pl, item, List.of(reward), 0, 0)) return;
        recordEventOpen(pl, "toptrungthu", 1);
        InventoryService.gI().sendItemBags(pl);
        CombineServiceNew.gI().sendEffectOpenItem(pl, item.template.iconID, (short)32083);
    }

    public void hopquanoel(Player pl, int num, Item item) {
        if (num != 1) return;
        List<Item> rewards = new ArrayList<>();
        if (Util.isTrue(40, 100)) rewards.add(ItemService.gI().createLegacyItem((short)925));
        Item reward = ItemService.gI().createLegacyItem((short)746);
        reward.itemOptions.add(new ItemOption(50, Util.nextInt(5, 15)));
        reward.itemOptions.add(new ItemOption(77, Util.nextInt(5, 15)));
        reward.itemOptions.add(new ItemOption(103, Util.nextInt(5, 15)));
        if (!Util.isTrue(1, 100)) reward.itemOptions.add(new ItemOption(93, 1));
        rewards.add(reward);
        if (!grant(pl, item, rewards, 0, 0)) return;
        recordEventOpen(pl, "TopNoel", 2);
        InventoryService.gI().sendItemBags(pl);
        CombineServiceNew.gI().sendEffectOpenItem(pl, item.template.iconID, reward.template.iconID);
    }

    public void hopQuaTanThu(Player pl, Item it) {
        if (pl.gender < 0 || pl.gender > 2 || !pl.inventory.itemsBag.contains(it) || it.quantity <= 0) return;
        List<Item> rewards = new ArrayList<>();
        int gender = pl.gender;
        int[] id = { gender, 6 + gender, 21 + gender, 27 + gender, 12, 194, 441, 442, 443, 444, 445, 446, 447 };
        int[] soluong = { 1, 1, 1, 1, 1, 1, 10, 10, 10, 10, 10, 10, 10 };
        int[] option = { 0, 0, 0, 0, 0, 73, 95, 96, 97, 98, 99, 100, 101 };
        int[] param = { 0, 0, 0, 0, 0, 0, 5, 5, 5, 3, 3, 5, 5 };
        int arrLength = id.length;

        for (int i = 0; i < arrLength; i++) {
            if (i < 5) {
                Item item = ItemService.gI().createLegacyItem((short) id[i]);
                RewardService.gI().initBaseOptionClothes(item.template.id, item.template.type, item.itemOptions);
                item.itemOptions.add(new ItemOption(107, 3));
                rewards.add(item);
            } else {
                Item item = ItemService.gI().createLegacyItem((short) id[i]);
                item.quantity = soluong[i];
                item.itemOptions.add(new ItemOption(option[i], param[i]));
                rewards.add(item);
            }
        }

        int[] idpet = { 916, 917, 918, 942, 943, 944, 1046, 1039, 1040 };

        Item item = ItemService.gI().createLegacyItem((short) idpet[Util.nextInt(0, idpet.length - 1)]);
        item.itemOptions.add(new ItemOption(50, Util.nextInt(5, 10)));
        item.itemOptions.add(new ItemOption(77, Util.nextInt(5, 10)));
        item.itemOptions.add(new ItemOption(103, Util.nextInt(5, 10)));
        item.itemOptions.add(new ItemOption(93, 3));
        rewards.add(item);

        if (!grant(pl, it, rewards, 0, 0)) return;
        InventoryService.gI().sendItemBags(pl);
        Service.getInstance().sendThongBao(pl, "Chúc bạn chơi game vui vẻ");
    }


    private void openbox2010(Player pl, Item item) {
        if (canOpen(pl, item)) {
            short[] temp = { 17, 16, 15, 675, 676, 677, 678, 679, 680, 681, 580, 581, 582 };
            int[][] gold = { { 5000, 20000 } };
            byte index = (byte) Util.nextInt(0, temp.length - 1);
            short[] icon = new short[2];
            icon[0] = item.template.iconID;

            Item it = ItemService.gI().createLegacyItem(temp[index]);

            if (temp[index] >= 15 && temp[index] <= 17) {
                it.itemOptions.add(new ItemOption(73, 0));

            } else if (temp[index] >= 580 && temp[index] <= 582 || temp[index] >= 675 && temp[index] <= 681) { // cải
                // trang

                it.itemOptions.add(new ItemOption(77, Util.nextInt(20, 30)));
                it.itemOptions.add(new ItemOption(103, Util.nextInt(20, 30)));
                it.itemOptions.add(new ItemOption(50, Util.nextInt(20, 30)));
                it.itemOptions.add(new ItemOption(95, Util.nextInt(5, 15)));
                it.itemOptions.add(new ItemOption(96, Util.nextInt(5, 15)));

                if (Util.isTrue(1, 200)) {
                    it.itemOptions.add(new ItemOption(74, 0));
                } else {
                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                }

            } else {
                it.itemOptions.add(new ItemOption(73, 0));
            }
            if (!grant(pl, item, List.of(it), 0, 0)) return;
            icon[1] = it.template.iconID;


            InventoryService.gI().sendItemBags(pl);

            CombineServiceNew.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
        } else {
            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
        }
    }

    private void capsule8thang3(Player pl, Item item) {
        if (canOpen(pl, item)) {
            short[] temp = { 17, 16, 15, 675, 676, 677, 678, 679, 680, 681, 580, 581, 582, 1154, 1155, 1156, 860, 1041,
                    1042, 1043, 1103, 1104, 1105, 1106, 954, 955 };
            byte index = (byte) Util.nextInt(0, temp.length - 1);
            short[] icon = new short[2];
            icon[0] = item.template.iconID;

            Item it = ItemService.gI().createLegacyItem(temp[index]);

            if (Util.isTrue(30, 100)) {
                int ruby = Util.nextInt(1, 5);
                if (!grant(pl, item, List.of(), 0, ruby)) return;
                CombineServiceNew.gI().sendEffectOpenItem(pl, item.template.iconID, (short) 7743);
                PlayerService.gI().sendInfoHpMpMoney(pl);
                InventoryService.gI().sendItemBags(pl);
                Service.getInstance().sendThongBao(pl, "Bạn nhận được " + ruby + " Hồng Ngọc");
                return;
            }
            if (it.template.type == 5) { // cải trang

                it.itemOptions.add(new ItemOption(50, Util.nextInt(20, 35)));
                it.itemOptions.add(new ItemOption(77, Util.nextInt(20, 35)));
                it.itemOptions.add(new ItemOption(103, Util.nextInt(20, 35)));
                it.itemOptions.add(new ItemOption(117, Util.nextInt(10, 20)));

            } else if (it.template.behaviorId() == 954 || it.template.behaviorId() == 955) {
                it.itemOptions.add(new ItemOption(50, Util.nextInt(10, 20)));
                it.itemOptions.add(new ItemOption(77, Util.nextInt(10, 20)));
                it.itemOptions.add(new ItemOption(103, Util.nextInt(10, 20)));
            }

            if (it.template.type == 5 || it.template.behaviorId() == 954 || it.template.behaviorId() == 955) {
                if (Util.isTrue(1, 200)) {
                    it.itemOptions.add(new ItemOption(74, 0));
                } else {
                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                }
            }
            if (!grant(pl, item, List.of(it), 0, 0)) return;
            icon[1] = it.template.iconID;


            InventoryService.gI().sendItemBags(pl);

            CombineServiceNew.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
        } else {
            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
        }
    }

    public void openboxsukien(Player pl, Item item, int idsukien) {
        if (!canOpen(pl, item)) return;
        try {
            switch (idsukien) {
                case 1:
                    if (Manager.EVENT_SEVER == idsukien) {
                        if (canOpen(pl, item)) {
                            short[] temp = { 16, 15, 865, 999, 1000, 1001, 739, 742, 743 };
                            int[][] gold = { { 5000, 20000 } };
                            byte index = (byte) Util.nextInt(0, temp.length - 1);
                            short[] icon = new short[2];
                            icon[0] = item.template.iconID;

                            Item it = ItemService.gI().createLegacyItem(temp[index]);

                            if (temp[index] >= 15 && temp[index] <= 16) {
                                it.itemOptions.add(new ItemOption(73, 0));

                            } else if (temp[index] == 865) {

                                it.itemOptions.add(new ItemOption(30, 0));

                                if (Util.isTrue(1, 30)) {
                                    it.itemOptions.add(new ItemOption(93, 365));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 999) { // mèo mun
                                it.itemOptions.add(new ItemOption(77, 15));
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(1, 50)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 1000) { // xiên cá
                                it.itemOptions.add(new ItemOption(103, 15));
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(1, 50)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 1001) { // Phóng heo
                                it.itemOptions.add(new ItemOption(50, 15));
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(1, 50)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }

                            } else if (temp[index] == 739) { // cải trang Billes

                                it.itemOptions.add(new ItemOption(77, Util.nextInt(30, 40)));
                                it.itemOptions.add(new ItemOption(103, Util.nextInt(30, 40)));
                                it.itemOptions.add(new ItemOption(50, Util.nextInt(30, 45)));

                                if (Util.isTrue(1, 100)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }

                            } else if (temp[index] == 742) { // cải trang Caufila

                                it.itemOptions.add(new ItemOption(77, Util.nextInt(30, 40)));
                                it.itemOptions.add(new ItemOption(103, Util.nextInt(30, 40)));
                                it.itemOptions.add(new ItemOption(50, Util.nextInt(30, 45)));

                                if (Util.isTrue(1, 100)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 743) { // chổi bay
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(1, 50)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }

                            } else {
                                it.itemOptions.add(new ItemOption(73, 0));
                            }
                            if (!grant(pl, item, List.of(it), 0, 0)) return;
                            icon[1] = it.template.iconID;


                            InventoryService.gI().sendItemBags(pl);

                            CombineServiceNew.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
                        } else {
                            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
                        }
                        break;
                    } else {
                        Service.getInstance().sendThongBao(pl, "Sự kiện đã kết thúc");
                    }
                    break;
                case ConstEvent.SU_KIEN_20_11:
                    if (Manager.EVENT_SEVER == idsukien) {
                        if (canOpen(pl, item)) {
                            short[] temp = { 16, 15, 1039, 954, 955, 710, 711, 1040, 2023, 999, 1000, 1001 };
                            byte index = (byte) Util.nextInt(0, temp.length - 1);
                            short[] icon = new short[2];
                            icon[0] = item.template.iconID;
                            Item it = ItemService.gI().createLegacyItem(temp[index]);
                            if (temp[index] >= 15 && temp[index] <= 16) {
                                it.itemOptions.add(new ItemOption(73, 0));
                            } else if (temp[index] == 1039) {
                                it.itemOptions.add(new ItemOption(50, 10));
                                it.itemOptions.add(new ItemOption(77, 10));
                                it.itemOptions.add(new ItemOption(103, 10));
                                it.itemOptions.add(new ItemOption(30, 0));
                                it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                            } else if (temp[index] == 954) {
                                it.itemOptions.add(new ItemOption(50, 15));
                                it.itemOptions.add(new ItemOption(77, 15));
                                it.itemOptions.add(new ItemOption(103, 15));
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(79, 80)) {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 955) {
                                it.itemOptions.add(new ItemOption(50, 20));
                                it.itemOptions.add(new ItemOption(77, 20));
                                it.itemOptions.add(new ItemOption(103, 20));
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(79, 80)) {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 710) {// cải trang quy lão kame
                                it.itemOptions.add(new ItemOption(50, 22));
                                it.itemOptions.add(new ItemOption(77, 20));
                                it.itemOptions.add(new ItemOption(103, 20));
                                it.itemOptions.add(new ItemOption(194, 0));
                                it.itemOptions.add(new ItemOption(160, 35));
                                if (Util.isTrue(99, 100)) {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 711) { // cải trang jacky chun
                                it.itemOptions.add(new ItemOption(50, 23));
                                it.itemOptions.add(new ItemOption(77, 21));
                                it.itemOptions.add(new ItemOption(103, 21));
                                it.itemOptions.add(new ItemOption(195, 0));
                                it.itemOptions.add(new ItemOption(160, 50));
                                if (Util.isTrue(99, 100)) {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 1040) {
                                it.itemOptions.add(new ItemOption(50, 10));
                                it.itemOptions.add(new ItemOption(77, 10));
                                it.itemOptions.add(new ItemOption(103, 10));
                                it.itemOptions.add(new ItemOption(30, 0));
                                it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                            } else if (temp[index] == 2023) {
                                it.itemOptions.add(new ItemOption(30, 0));
                            } else if (temp[index] == 999) { // mèo mun
                                it.itemOptions.add(new ItemOption(77, 15));
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(1, 50)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 1000) { // xiên cá
                                it.itemOptions.add(new ItemOption(103, 15));
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(1, 50)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else if (temp[index] == 1001) { // Phóng heo
                                it.itemOptions.add(new ItemOption(50, 15));
                                it.itemOptions.add(new ItemOption(30, 0));
                                if (Util.isTrue(1, 50)) {
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                            } else {
                                it.itemOptions.add(new ItemOption(73, 0));
                            }
                            int ruby = Util.nextInt(1, 5);
                            if (!grant(pl, item, List.of(it), 0, ruby)) return;
                            icon[1] = it.template.iconID;
                            CombineServiceNew.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
                            InventoryService.gI().sendItemBags(pl);
                            PlayerService.gI().sendInfoHpMpMoney(pl);
                            Service.getInstance().sendThongBao(pl, "Bạn được tặng kèm " + ruby + " Hồng Ngọc");
                        } else {
                            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
                        }
                    } else {
                        Service.getInstance().sendThongBao(pl, "Sự kiện đã kết thúc");
                    }
                    break;
                case ConstEvent.SU_KIEN_NOEL:
                    if (Manager.EVENT_SEVER == idsukien) {
                        if (canOpen(pl, item)) {
                            int spl = Util.nextInt(441, 445);
                            int dnc = Util.nextInt(220, 224);
                            int nr = Util.nextInt(16, 18);
                            int nrBang = Util.nextInt(926, 931);

                            if (Util.isTrue(5, 90)) {
                                int ruby = Util.nextInt(1, 3);
                                if (!grant(pl, item, List.of(), 0, ruby)) return;
                                CombineServiceNew.gI().sendEffectOpenItem(pl, item.template.iconID, (short) 7743);
                                PlayerService.gI().sendInfoHpMpMoney(pl);
                                InventoryService.gI().sendItemBags(pl);
                                Service.getInstance().sendThongBao(pl, "Bạn nhận được " + ruby + " Hồng Ngọc");
                            } else {
                                int[] temp = { spl, dnc, nr, nrBang, 387, 390, 393, 821, 822, 746, 380, 999, 1000, 1001,
                                        936, 2022 };
                                byte index = (byte) Util.nextInt(0, temp.length - 1);
                                short[] icon = new short[2];
                                icon[0] = item.template.iconID;
                                Item it = ItemService.gI().createLegacyItem((short) temp[index]);

                                if (temp[index] >= 441 && temp[index] <= 443) {// sao pha le
                                    it.itemOptions.add(new ItemOption(temp[index] - 346, 5));
                                    it.quantity = 10;
                                } else if (temp[index] >= 444 && temp[index] <= 445) {
                                    it.itemOptions.add(new ItemOption(temp[index] - 346, 3));
                                    it.quantity = 10;
                                } else if (temp[index] >= 220 && temp[index] <= 224) { // da nang cap
                                    it.quantity = 10;
                                } else if (temp[index] >= 387 && temp[index] <= 393) { // mu noel do
                                    it.itemOptions.add(new ItemOption(50, Util.nextInt(30, 40)));
                                    it.itemOptions.add(new ItemOption(77, Util.nextInt(30, 40)));
                                    it.itemOptions.add(new ItemOption(103, Util.nextInt(30, 40)));
                                    it.itemOptions.add(new ItemOption(80, Util.nextInt(10, 20)));
                                    it.itemOptions.add(new ItemOption(106, 0));
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 3)));
                                    it.itemOptions.add(new ItemOption(199, 0));
                                } else if (temp[index] == 936) { // tuan loc
                                    it.itemOptions.add(new ItemOption(50, Util.nextInt(5, 10)));
                                    it.itemOptions.add(new ItemOption(77, Util.nextInt(5, 10)));
                                    it.itemOptions.add(new ItemOption(103, Util.nextInt(5, 10)));
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(3, 30)));
                                } else if (temp[index] == 822) { // cay thong noel
                                    it.itemOptions.add(new ItemOption(50, Util.nextInt(10, 20)));
                                    it.itemOptions.add(new ItemOption(77, Util.nextInt(10, 20)));
                                    it.itemOptions.add(new ItemOption(103, Util.nextInt(10, 20)));
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(3, 30)));
                                    it.itemOptions.add(new ItemOption(30, 0));
                                    it.itemOptions.add(new ItemOption(74, 0));
                                } else if (temp[index] == 746) { // xe truot tuyet
                                    it.itemOptions.add(new ItemOption(74, 0));
                                    it.itemOptions.add(new ItemOption(30, 0));
                                    if (Util.isTrue(99, 100)) {
                                        it.itemOptions.add(new ItemOption(93, Util.nextInt(30, 360)));
                                    }
                                } else if (temp[index] == 999) { // mèo mun
                                    it.itemOptions.add(new ItemOption(77, 15));
                                    it.itemOptions.add(new ItemOption(74, 0));
                                    it.itemOptions.add(new ItemOption(30, 0));
                                    if (Util.isTrue(99, 100)) {
                                        it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                    }
                                } else if (temp[index] == 1000) { // xiên cá
                                    it.itemOptions.add(new ItemOption(103, 15));
                                    it.itemOptions.add(new ItemOption(74, 0));
                                    it.itemOptions.add(new ItemOption(30, 0));
                                    if (Util.isTrue(99, 100)) {
                                        it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                    }
                                } else if (temp[index] == 1001) { // Phóng heo
                                    it.itemOptions.add(new ItemOption(50, 15));
                                    it.itemOptions.add(new ItemOption(74, 0));
                                    it.itemOptions.add(new ItemOption(30, 0));
                                    if (Util.isTrue(99, 100)) {
                                        it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                    }
                                } else if (temp[index] == 2022 || temp[index] == 821) {
                                    it.itemOptions.add(new ItemOption(30, 0));
                                } else {
                                    it.itemOptions.add(new ItemOption(73, 0));
                                }
                                if (!grant(pl, item, List.of(it), 0, 0)) return;
                                icon[1] = it.template.iconID;
                                CombineServiceNew.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
                                InventoryService.gI().sendItemBags(pl);
                            }
                        } else {
                            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
                        }
                    } else {
                        Service.getInstance().sendThongBao(pl, "Sự kiện đã kết thúc");
                    }
                    break;
                case ConstEvent.SU_KIEN_TET:
                    if (Manager.EVENT_SEVER == idsukien) {
                        if (canOpen(pl, item)) {
                            short[] icon = new short[2];
                            icon[0] = item.template.iconID;
                            RandomCollection<Integer> rd = Manager.HOP_QUA_TET;
                            int tempID = rd.next();
                            Item it = ItemService.gI().createLegacyItem((short) tempID);
                            if (it.template.type == 11) {// FLAGBAG
                                it.itemOptions.add(new ItemOption(50, Util.nextInt(5, 20)));
                                it.itemOptions.add(new ItemOption(77, Util.nextInt(5, 20)));
                                it.itemOptions.add(new ItemOption(103, Util.nextInt(5, 20)));
                            } else if (tempID >= 1159 && tempID <= 1161) {
                                it.itemOptions.add(new ItemOption(50, Util.nextInt(20, 30)));
                                it.itemOptions.add(new ItemOption(77, Util.nextInt(20, 30)));
                                it.itemOptions.add(new ItemOption(103, Util.nextInt(20, 30)));
                                it.itemOptions.add(new ItemOption(106, 0));
                            } else if (tempID == ConstItem.CAI_TRANG_SSJ_3_WHITE) {
                                it.itemOptions.add(new ItemOption(50, Util.nextInt(30, 40)));
                                it.itemOptions.add(new ItemOption(77, Util.nextInt(30, 40)));
                                it.itemOptions.add(new ItemOption(103, Util.nextInt(30, 40)));
                                it.itemOptions.add(new ItemOption(5, Util.nextInt(10, 25)));
                                it.itemOptions.add(new ItemOption(104, Util.nextInt(5, 15)));
                            }
                            int type = it.template.type;
                            if (type == 5 || type == 11) {// cải trang & flagbag
                                if (Util.isTrue(199, 200)) {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                                }
                                it.itemOptions.add(new ItemOption(199, 0));// KHÔNG THỂ GIA HẠN
                            } else if (type == 23) {// thú cưỡi
                                if (Util.isTrue(199, 200)) {
                                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 5)));
                                }
                            }
                            if (tempID >= ConstItem.MANH_AO && tempID <= ConstItem.MANH_GANG_TAY) {
                                it.quantity = Util.nextInt(5, 15);
                            } else {
                                it.itemOptions.add(new ItemOption(74, 0));
                            }
                            icon[1] = it.template.iconID;
                            if (!grant(pl, item, List.of(it), 0, 0)) return;
                            CombineServiceNew.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
                            InventoryService.gI().sendItemBags(pl);
                            break;
                        } else {
                            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
                        }
                    } else {
                        Service.getInstance().sendThongBao(pl, "Sự kiện đã kết thúc");
                    }
                    break;
            }
        } catch (Exception e) {
            logger.error("Lỗi mở hộp quà", e);
        }
    }

    private void openboxkichhoat(Player pl, Item item) {
        if (canOpen(pl, item)) {
            short[] temp = { 76, 188, 189, 190, 441, 442, 447, 2010, 2009, 865, 938, 939, 940, 16, 17, 18, 19, 20, 946,
                    947, 948, 382, 383, 384, 385 };
            int[][] gold = { { 5000, 20000 } };
            byte index = (byte) Util.nextInt(0, temp.length - 1);
            short[] icon = new short[2];
            icon[0] = item.template.iconID;
            List<Item> rewards = new ArrayList<>();
            int goldReward = 0;
            if (index <= 3 && index >= 0) {
                goldReward = Util.nextInt(gold[0][0], gold[0][1]);
                icon[1] = 930;
            } else {

                Item it = ItemService.gI().createLegacyItem(temp[index]);
                if (temp[index] == 441) {
                    it.itemOptions.add(new ItemOption(95, 5));
                } else if (temp[index] == 442) {
                    it.itemOptions.add(new ItemOption(96, 5));
                } else if (temp[index] == 447) {
                    it.itemOptions.add(new ItemOption(101, 5));
                } else if (temp[index] >= 2009 && temp[index] <= 2010) {
                    it.itemOptions.add(new ItemOption(30, 0));
                } else if (temp[index] == 865) {
                    it.itemOptions.add(new ItemOption(30, 0));
                    if (Util.isTrue(1, 20)) {
                        it.itemOptions.add(new ItemOption(93, 365));
                    } else {
                        it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                    }
                } else if (temp[index] >= 938 && temp[index] <= 940) {
                    it.itemOptions.add(new ItemOption(77, 35));
                    it.itemOptions.add(new ItemOption(103, 35));
                    it.itemOptions.add(new ItemOption(50, 35));
                    if (Util.isTrue(1, 50)) {
                        it.itemOptions.add(new ItemOption(116, 0));
                    } else {
                        it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                    }
                } else if (temp[index] >= 946 && temp[index] <= 948) {
                    it.itemOptions.add(new ItemOption(77, 35));
                    it.itemOptions.add(new ItemOption(103, 35));
                    it.itemOptions.add(new ItemOption(50, 35));
                    if (Util.isTrue(1, 20)) {
                        it.itemOptions.add(new ItemOption(93, 365));
                    } else {
                        it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 30)));
                    }
                } else {
                    it.itemOptions.add(new ItemOption(73, 0));
                }
                rewards.add(it);
                icon[1] = it.template.iconID;

            }
            if (!grant(pl, item, rewards, goldReward, 0)) return;
            PlayerService.gI().sendInfoHpMpMoney(pl);
            InventoryService.gI().sendItemBags(pl);

            CombineServiceNew.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
        } else {
            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
        }
    }

    private void openPhieuCaiTrangHaiTac(Player pl, Item item) {
        if (canOpen(pl, item)) {
            Item ct = ItemService.gI().createLegacyItem((short) Util.nextInt(618, 626));
            ct.itemOptions.add(new ItemOption(147, 3));
            ct.itemOptions.add(new ItemOption(77, 3));
            ct.itemOptions.add(new ItemOption(103, 3));
            ct.itemOptions.add(new ItemOption(149, 0));
            if (item.template.behaviorId() == 2006) {
                ct.itemOptions.add(new ItemOption(93, Util.nextInt(1, 7)));
            } else if (item.template.behaviorId() == 2007) {
                ct.itemOptions.add(new ItemOption(93, Util.nextInt(7, 30)));
            }
            if (!grant(pl, item, List.of(ct), 0, 0)) return;
            InventoryService.gI().sendItemBags(pl);
            CombineServiceNew.gI().sendEffectOpenItem(pl, item.template.iconID, ct.template.iconID);
        } else {
            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
        }
    }

    private void eatGrapes(Player pl, Item item) {
        int percentCurrentStatima = pl.nPoint.stamina * 100 / pl.nPoint.maxStamina;
        if (percentCurrentStatima > 50) {
            Service.getInstance().sendThongBao(pl, "Thể lực vẫn còn trên 50%");
            return;
        } else if (item.template.behaviorId() == 211) {
            pl.nPoint.stamina = pl.nPoint.maxStamina;
            Service.getInstance().sendThongBao(pl, "Thể lực của bạn đã được hồi phục 100%");
        } else if (item.template.behaviorId() == 212) {
            pl.nPoint.stamina += (pl.nPoint.maxStamina * 20 / 100);
            Service.getInstance().sendThongBao(pl, "Thể lực của bạn đã được hồi phục 20%");
        }
        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
        InventoryService.gI().sendItemBags(pl);
        PlayerService.gI().sendCurrentStamina(pl);
    }

    private void openCSKB(Player pl, Item item) {
        if (canOpen(pl, item)) {
            short[] temp = { 76, 188, 189, 190, 381, 382, 383, 384, 385 };
            int[][] gold = { { 5000, 20000 } };
            byte index = (byte) Util.nextInt(0, temp.length - 1);
            short[] icon = new short[2];
            icon[0] = item.template.iconID;
            List<Item> rewards = new ArrayList<>();
            int goldReward = 0;
            if (index <= 3) {
                goldReward = Util.nextInt(gold[0][0], gold[0][1]);
                icon[1] = 930;
            } else {
                Item it = ItemService.gI().createLegacyItem(temp[index]);
                it.itemOptions.add(new ItemOption(73, 0));
                rewards.add(it);
                icon[1] = it.template.iconID;
            }
            if (!grant(pl, item, rewards, goldReward, 0)) return;
            PlayerService.gI().sendInfoHpMpMoney(pl);
            InventoryService.gI().sendItemBags(pl);

            CombineServiceNew.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
        } else {
            Service.getInstance().sendThongBao(pl, "Hàng trang đã đầy");
        }
    }

    private void useItemTime(Player pl, Item item) {
        boolean updatePoint = false;
        switch (nro.models.item.ItemIdAliases.behaviorId(item.template.id)) {
            case 382: // bổ huyết
                if (pl.itemTime.isUseBoHuyet2) {
                    Service.getInstance().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                    return;
                }
                pl.itemTime.lastTimeBoHuyet = System.currentTimeMillis();
                pl.itemTime.isUseBoHuyet = true;
                updatePoint = true;
                break;
            case 383: // bổ khí
                if (pl.itemTime.isUseBoKhi2) {
                    Service.getInstance().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                    return;
                }
                pl.itemTime.lastTimeBoKhi = System.currentTimeMillis();
                pl.itemTime.isUseBoKhi = true;
                updatePoint = true;
                break;
            case 384: // giáp xên
                if (pl.itemTime.isUseGiapXen2) {
                    Service.getInstance().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                    return;
                }
                pl.itemTime.lastTimeGiapXen = System.currentTimeMillis();
                pl.itemTime.isUseGiapXen = true;
                updatePoint = true;
                break;
            case 381: // cuồng nộ
                if (pl.itemTime.isUseCuongNo2) {
                    Service.getInstance().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                    return;
                }
                pl.itemTime.lastTimeCuongNo = System.currentTimeMillis();
                pl.itemTime.isUseCuongNo = true;
                updatePoint = true;
                break;
            case 385: // ẩn danh
            case ConstItem.AN_DANH_2:
                pl.itemTime.lastTimeAnDanh = System.currentTimeMillis();
                pl.itemTime.isUseAnDanh = true;
                break;
            case ConstItem.BO_HUYET_2: // bổ huyết 2
                if (pl.itemTime.isUseBoHuyet) {
                    Service.getInstance().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                    return;
                }
                pl.itemTime.lastTimeBoHuyet2 = System.currentTimeMillis();
                pl.itemTime.isUseBoHuyet2 = true;
                updatePoint = true;
                break;
            case ConstItem.BO_KHI_2: // bổ khí 2
                if (pl.itemTime.isUseBoKhi) {
                    Service.getInstance().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                    return;
                }
                pl.itemTime.lastTimeBoKhi2 = System.currentTimeMillis();
                pl.itemTime.isUseBoKhi2 = true;
                updatePoint = true;
                break;
            case ConstItem.GIAP_XEN_BO_HUNG_2: // giáp xên 2
                if (pl.itemTime.isUseGiapXen) {
                    Service.getInstance().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                    return;
                }
                pl.itemTime.lastTimeGiapXen2 = System.currentTimeMillis();
                pl.itemTime.isUseGiapXen2 = true;
                updatePoint = true;
                break;
            case ConstItem.CUONG_NO_2: // cuồng nộ 2
                if (pl.itemTime.isUseCuongNo) {
                    Service.getInstance().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                    return;
                }
                pl.itemTime.lastTimeCuongNo2 = System.currentTimeMillis();
                pl.itemTime.isUseCuongNo2 = true;
                updatePoint = true;
                break;
            case 379: // máy dò
                pl.itemTime.lastTimeUseMayDo = System.currentTimeMillis();
                pl.itemTime.isUseMayDo = true;
                break;
            case 663: // bánh pudding
            case 664: // xúc xíc
            case 665: // kem dâu
            case 666: // mì ly
            case 667: // sushi
                pl.itemTime.lastTimeEatMeal = System.currentTimeMillis();
                pl.itemTime.isEatMeal = true;
                ItemTimeService.gI().removeItemTime(pl, pl.itemTime.iconMeal);
                pl.itemTime.iconMeal = item.template.iconID;
                updatePoint = true;
                break;
            case ConstItem.BANH_CHUNG_CHIN:
                pl.itemTime.lastTimeBanhChung = System.currentTimeMillis();
                pl.itemTime.isUseBanhChung = true;
                updatePoint = true;
                break;
            case ConstItem.BANH_TET_CHIN:
                pl.itemTime.lastTimeBanhTet = System.currentTimeMillis();
                pl.itemTime.isUseBanhTet = true;
                updatePoint = true;
        }
        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
        if (updatePoint) {
            Service.getInstance().point(pl);
        }
        ItemTimeService.gI().sendAllItemTime(pl);
        InventoryService.gI().sendItemBags(pl);
    }

    private void controllerCallRongThan(Player pl, Item item) {
        int tempId = item.template.behaviorId();
        if (tempId >= SummonDragon.NGOC_RONG_1_SAO && tempId <= SummonDragon.NGOC_RONG_7_SAO) {
            switch (tempId) {
                case SummonDragon.NGOC_RONG_1_SAO:
                case SummonDragon.NGOC_RONG_2_SAO:
                case SummonDragon.NGOC_RONG_3_SAO:
                    SummonDragon.gI().openMenuSummonShenron(pl, (byte) (tempId - 13), SummonDragon.DRAGON_SHENRON);
                    break;
                default:
                    NpcService.gI().createMenuConMeo(pl, ConstNpc.TUTORIAL_SUMMON_DRAGON, -1,
                            "Bạn chỉ có thể gọi rồng từ ngọc 3 sao, 2 sao, 1 sao", "Hướng\ndẫn thêm\n(mới)", "OK");
                    break;
            }
        } else if (tempId == SummonDragon.NGOC_RONG_SIEU_CAP) {
            SummonDragon.gI().openMenuSummonShenron(pl, (byte) 1015, SummonDragon.DRAGON_BLACK_SHENRON);
        } else if (tempId >= SummonDragon.NGOC_RONG_BANG[0] && tempId <= SummonDragon.NGOC_RONG_BANG[6]) {
            switch (tempId) {
                case 925:
                    SummonDragon.gI().openMenuSummonShenron(pl, (byte) 925, SummonDragon.DRAGON_ICE_SHENRON);
                    break;
                default:
                    Service.getInstance().sendThongBao(pl, "Bạn chỉ có thể gọi rồng băng từ ngọc 1 sao");
                    break;
            }
        }
    }

    private void learnSkill(Player pl, Item item) {
        Message msg;
        try {
            if (item.template.gender == pl.gender || item.template.gender == 3) {
                String[] subName = item.template.name.split("");
                byte level = Byte.parseByte(subName[subName.length - 1]);
                Skill curSkill = SkillUtil.getSkillByItemID(pl, item.template.id);
                if (curSkill.point == 7) {
                    Service.getInstance().sendThongBao(pl, "Kỹ năng đã đạt tối đa!");
                } else {
                    if (curSkill.point == 0) {
                        if (level == 1) {
                            curSkill = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(item.template.id),
                                    level);
                            SkillUtil.setSkill(pl, curSkill);
                            InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                            msg = Service.getInstance().messageSubCommand((byte) 23);
                            msg.writer().writeShort(curSkill.skillId);
                            pl.sendMessage(msg);
                            msg.cleanup();
                        } else {
                            Skill skillNeed = SkillUtil
                                    .createSkill(SkillUtil.getTempSkillSkillByItemID(item.template.id), level);
                            Service.getInstance().sendThongBao(pl,
                                    "Vui lòng học " + skillNeed.template.name + " cấp " + skillNeed.point + " trước!");
                        }
                    } else {
                        if (curSkill.point + 1 == level) {
                            curSkill = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(item.template.id),
                                    level);
                            // System.out.println(curSkill.template.name + " - " + curSkill.point);
                            SkillUtil.setSkill(pl, curSkill);
                            InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                            msg = Service.getInstance().messageSubCommand((byte) 62);
                            msg.writer().writeShort(curSkill.skillId);
                            pl.sendMessage(msg);
                            msg.cleanup();
                        } else {
                            Service.getInstance().sendThongBao(pl, "Vui lòng học " + curSkill.template.name + " cấp "
                                    + (curSkill.point + 1) + " trước!");
                        }
                    }
                    InventoryService.gI().sendItemBags(pl);
                }
            } else {
                Service.getInstance().sendThongBao(pl, "Không thể thực hiện");

            }
        } catch (Exception e) {
            Log.error(UseItem.class, e);
        }
    }

    private void useTDLT(Player pl, Item item) {
        if (pl.itemTime.isUseTDLT) {
            ItemTimeService.gI().turnOffTDLT(pl, item);
        } else {
            ItemTimeService.gI().turnOnTDLT(pl, item);
        }
    }

    private void usePorata(Player pl) {
        if (pl.pet == null || pl.fusion.typeFusion == 4) {
            Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
        } else {
            if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
                pl.pet.fusion(true);
            } else {
                pl.pet.unFusion();
            }
        }
    }

    private void usePorata2(Player pl) {
        if (pl.pet == null || pl.fusion.typeFusion == 4 || pl.fusion.typeFusion == 6 || pl.fusion.typeFusion == 10
                || pl.fusion.typeFusion == 12) {
            Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
        } else if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
            pl.pet.fusion2(true);
        } else {
            pl.pet.unFusion();
        }
    }

    private void openCapsuleUI(Player pl) {
        if (pl.isHoldNamecBall) {
            NamekBallWar.gI().dropBall(pl);
            Service.getInstance().sendFlagBag(pl);
        }
        pl.iDMark.setTypeChangeMap(ConstMap.CHANGE_CAPSULE);
        ChangeMapService.gI().openChangeMapTab(pl);
    }

    public void choseMapCapsule(Player pl, int index) {
        int zoneId = -1;
        if (index < 0 || index >= pl.mapCapsule.size()) {
            return;
        }
        Zone zoneChose = pl.mapCapsule.get(index);
        if (index != 0 || zoneChose.map.mapId == 21 || zoneChose.map.mapId == 22 || zoneChose.map.mapId == 23) {
            if (!(pl.zone != null && pl.zone instanceof ZSnakeRoad)) {
                pl.mapBeforeCapsule = pl.zone;
            } else {
                pl.mapBeforeCapsule = null;
            }
        } else {
            zoneId = pl.mapBeforeCapsule != null ? pl.mapBeforeCapsule.zoneId : -1;
            pl.mapBeforeCapsule = null;
        }
        ChangeMapService.gI().changeMapBySpaceShip(pl, pl.mapCapsule.get(index).map.mapId, zoneId, -1);
    }

    private void upSkillPet(Player pl, Item item) {
        if (pl.pet == null) {
            Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        try {
            switch (nro.models.item.ItemIdAliases.behaviorId(item.template.id)) {
                case 402: // skill 1
                    if (SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 0)) {
                        Service.getInstance().chatJustForMe(pl, pl.pet, "Cảm ơn sư phụ");
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    } else {
                        Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
                    }
                    break;
                case 403: // skill 2
                    if (SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 1)) {
                        Service.getInstance().chatJustForMe(pl, pl.pet, "Cảm ơn sư phụ");
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    } else {
                        Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
                    }
                    break;
                case 404: // skill 3
                    if (SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 2)) {
                        Service.getInstance().chatJustForMe(pl, pl.pet, "Cảm ơn sư phụ");
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    } else {
                        Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
                    }
                    break;
                case 759: // skill 4
                    if (SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 3)) {
                        Service.getInstance().chatJustForMe(pl, pl.pet, "Cảm ơn sư phụ");
                        InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    } else {
                        Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
                    }
                    break;
            }
        } catch (Exception e) {
            Service.getInstance().sendThongBao(pl, "Không thể thực hiện");
        }
    }

    private void Chuong(Player player, Item item) {
        if (player.zone == null || player.isDie() || !canOpen(player, item)) return;
        int x = player.location.x;
        if (x < 0 || x >= player.zone.map.mapWidth) return;
        List<Player> bosses = player.zone.getBosses();
        Boss tuanLoc = (Boss) bosses.stream()
                .filter(boss -> boss instanceof Boss && boss.id == BossFactory.TUAN_LOC_EVENT && !player.isDie())
                .findFirst()
                .orElse(null);
        if (tuanLoc == null) {
            Service.getInstance().sendThongBao(player, "Không tìm thấy tuần lộc");
            return;
        }
        TuanLocEvent tuanlocEvent = (TuanLocEvent) tuanLoc;
        boolean isSuccess = Util.nextInt(100) < 10;
        Item reward = null;
        if (isSuccess) {
            reward = ItemService.gI().createLegacyItem((short)2152);
            if (!Util.isTrue(1, 100)) reward.itemOptions.add(new ItemOption(93, 1));
            reward.itemOptions.add(new ItemOption(50, Util.nextInt(5, 13)));
            reward.itemOptions.add(new ItemOption(77, Util.nextInt(5, 13)));
            reward.itemOptions.add(new ItemOption(103, Util.nextInt(5, 13)));
        }
        synchronized (bellClaimLock) {
            if (tuanlocEvent.checkNhatChuong()) {
                Service.gI().sendThongBao(player, "Đã có người đến trước, hãy đến sớm hơn"); return;
            }
            if (!grant(player, item, reward == null ? List.of() : List.of(reward), 0, 0)) return;
            tuanlocEvent.NhatChuong();
        }
        Service.gI().chat(tuanLoc, "Ứ ứ nhạc đâu mà bay vậy");
        int y = player.zone.map.yPhysicInTop(x, player.location.y - 24);
        ItemMap itemMap = new ItemMap(player.zone, 2150, 1, x, y, player.id);
        itemMap.isPickedUp = true;
        itemMap.createTime -= 23000;
        Service.getInstance().dropItemMap(player.zone, itemMap);

        InventoryService.gI().sendItemBags(player);

        if (isSuccess) {
            Item vatpham = reward;
            new Thread(() -> {
                try {
                    Thread.sleep(5000);
                    Service.getInstance().sendThongBao(player, "Bạn vừa nhận được " + vatpham.template.name);
                    InventoryService.gI().sendItemBags(player);
                } catch (InterruptedException e) {

                }
            }).start();
        } else {
            new Thread(() -> {
                try {
                    Thread.sleep(5000);
                    Service.getInstance().sendThongBao(player, "Chúc bạn may mắn lần sau ");
                } catch (InterruptedException e) {
                }
            }).start();
        }
    }
}
