package nro.services.func;

import nro.consts.ConstItem;
import nro.consts.ConstNpc;
import nro.lib.RandomCollection;
import nro.models.item.Item;
import nro.models.item.ItemOption;
import nro.models.npc.Npc;
import nro.models.npc.NpcManager;
import nro.models.player.Player;
import nro.server.ServerLog;
import nro.server.ServerNotify;
import nro.server.io.Message;
import nro.services.InventoryService;
import nro.services.ItemService;
import nro.services.RewardService;
import nro.services.Service;
import nro.services.CrystalStarService;
import nro.utils.Util;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;

import nro.models.player.Inventory;

/**
 * @author 💖 YTB ThanhBN 💖
 *
 */
public class CombineServiceNew {

    public static final int DOI_HOP_QUA_HALLOWEEN = 5712;

    private static final int COST_DOI_VE_DOI_DO_HUY_DIET = 500000000;
    private static final long COST_DAP_DO_KICH_HOAT = 500000000;
    private static final long COST_NANG_CAP_DO_TL = 500000000;
    private static final int COST_DOI_MANH_KICH_HOAT = 500000000;
    private static final int COST_GIA_HAN_CAI_TRANG = 500000000;
    private static final int COST = 500000000;

    private static final int TIME_COMBINE = 500;

    private static final byte MAX_STAR_ITEM = 10;
    private static final byte MAX_LEVEL_ITEM = 7;
    static final int CUONG_HOA_SPL_OPTION = 270;

    private static final byte OPEN_TAB_COMBINE = 0;
    private static final byte REOPEN_TAB_COMBINE = 1;
    private static final byte COMBINE_SUCCESS = 2;
    private static final byte COMBINE_FAIL = 3;
    private static final byte COMBINE_CHANGE_OPTION = 4;
    private static final byte COMBINE_DRAGON_BALL = 5;
    public static final byte OPEN_ITEM = 6;

    public static final int EP_SAO_TRANG_BI = 500;
    public static final int PHA_LE_HOA_TRANG_BI = 501;
    public static final int CHUYEN_HOA_TRANG_BI = 502;
    public static final int DOI_VE_HUY_DIET = 503;
    public static final int DAP_SET_KICH_HOAT = 504;

    public static final int DOI_MANH_KICH_HOAT = 505;
    public static final int NANG_CAP_SKH = 5287;
    public static final int NANG_CAP_DO_TL = 712;
    public static final int NANG_CAP_VAT_PHAM = 506;

    public static final int NANG_CAP_BONG_TAI = 507;
    public static final int MO_CHI_SO_BONG_TAI = 519;

    public static final int LAM_PHEP_NHAP_DA = 508;
    public static final int NHAP_NGOC_RONG = 509;
    public static final int CHE_TAO_DO_THIEN_SU = 510;
    public static final int DAP_SET_KICH_HOAT_CAO_CAP = 511;
    public static final int GIA_HAN_CAI_TRANG = 512;
    public static final int NANG_CAP_DO_THIEN_SU = 513;
    public static final int PHA_LE_HOA_TRANG_BI_X10 = 514;

    // START _ SÁCH TUYỆT KỸ //
    public static final int GIAM_DINH_SACH = 515;
    public static final int TAY_SACH = 516;
    public static final int NANG_CAP_SACH_TUYET_KY = 517;
    public static final int PHUC_HOI_SACH = 518;
    public static final int PHAN_RA_SACH = 520;
    // END _ SÁCH TUYỆT KỸ //s

    // START _ PHA LÊ HÓA NEW //
    public static final int NANG_CAP_SAO_PHA_LE = 521;
    public static final int DANH_BONG_SAO_PHA_LE = 522;
    public static final int CUONG_HOA_LO_SAO_PHA_LE = 523;
    public static final int TAO_DA_HEMATILE = 524;
    public static final int GO_SAO_PHA_LE_10 = 527;
    // END _ PHA LÊ HÓA NEW //

    // START _ CHUYEN HOA TRANG BI //
    public static final int CHUYEN_HOA_BANG_VANG = 525;
    public static final int CHUYEN_HOA_BANG_NGOC = 526;

    // END _ CHUYEN HOA TRANG BI //
    private static final int GOLD_MOCS_BONG_TAI = 500_000_000;
    private static final int Gem_MOCS_BONG_TAI = 250;

    private static final int GOLD_BONG_TAI2 = 5_000_000;
    private static final int GEM_BONG_TAI2 = 20;

    private static final int GOLD_BONG_TAI = 500_000_000;
    private static final int GEM_BONG_TAI = 5_000;
    private static final int RATIO_BONG_TAI = 15;
    private static final int RATIO_NANG_CAP = 22;

    private final Npc baHatMit;

    private final Npc obito;

    private final Npc whis;

    private static CombineServiceNew i;

    public CombineServiceNew() {
        this.baHatMit = NpcManager.getNpc(ConstNpc.BA_HAT_MIT);

        this.whis = NpcManager.getNpc(ConstNpc.WHIS);

        this.obito = NpcManager.getNpc(ConstNpc.OBITO);

    }

    public static CombineServiceNew gI() {
        if (i == null) {
            i = new CombineServiceNew();
        }
        return i;
    }

    /**
     * Mở tab đập đồ
     *
     * @param player
     * @param type   kiểu đập đồ
     */
    public void openTabCombine(Player player, int type) {
        synchronized (player) {
            player.combineNew.setTypeCombine(type);
            Message msg;
            try {
                msg = new Message(-81);
                msg.writer().writeByte(OPEN_TAB_COMBINE);
                msg.writer().writeUTF(getTextInfoTabCombine(type));
                msg.writer().writeUTF(getTextTopTabCombine(type));
                if (player.iDMark.getNpcChose() != null) msg.writer().writeShort(player.iDMark.getNpcChose().tempId);
                player.sendMessage(msg); msg.cleanup();
            } catch (Exception e) {
            }
        }
    }

    // public int calculateChiSO1(Item trangbiChuyenHoa, int levelTrangBi, int
    // soLanRotCap) {
    //
    // int chiSO1_trangBiCanChuyenHoa = 0;
    //
    // int chiSO_DaTangCap = trangbiChuyenHoa.itemOptions.get(0).param +
    // (trangbiChuyenHoa.itemOptions.get(0).param * (levelTrangBi * 10 / 100));
    //
    // if (soLanRotCap != 0) {
    // chiSO1_trangBiCanChuyenHoa = chiSO_DaTangCap - chiSO_DaTangCap * (
    // soLanRotCap * 10 / 100);
    // } else {
    // chiSO1_trangBiCanChuyenHoa = chiSO_DaTangCap;
    // }
    //
    // System.out.println(chiSO1_trangBiCanChuyenHoa);
    //
    // return chiSO1_trangBiCanChuyenHoa;
    //
    // }
    private float getRationangbt(int lvbt) { // tile dap do chi hat mit
        return 50f;
    }

    /**
     * Hiển thị thông tin đập đồ
     *
     * @param player
     */
    public void showInfoCombine(Player player, int[] indexes) {
        if (player == null || player.inventory == null || player.combineNew == null) return;
        synchronized (player) {
            player.combineNew.clearItemCombine();
            player.combineNew.clearParamCombine();
            player.iDMark.setIndexMenu(ConstNpc.IGNORE_MENU);
            if (indexes == null || indexes.length == 0 || indexes.length > player.inventory.itemsBag.size()) return;
            java.util.Set<Integer> selected = new java.util.HashSet<>();
            for (int index : indexes) {
                if (index < 0 || index >= player.inventory.itemsBag.size() || !selected.add(index)) {
                    player.combineNew.clearItemCombine(); return;
                }
                Item item = player.inventory.itemsBag.get(index);
                if (item == null || !item.isNotNullItem() || item.quantity <= 0
                        || player.combineNew.itemsCombine.contains(item)) {
                    player.combineNew.clearItemCombine(); return;
                }
                player.combineNew.itemsCombine.add(item);
            }
            showInfoCombine(player);
            int menu = player.iDMark.getIndexMenu();
            if (menu == ConstNpc.MENU_START_COMBINE || menu == ConstNpc.MENU_NANG_CAP_DO_TS) {
                player.combineNew.preparedType = player.combineNew.typeCombine;
                player.combineNew.preparedItems.addAll(InventoryService.gI().copyList(player.combineNew.itemsCombine));
            }
        }
    }

    private void showInfoCombine(Player player) {
        switch (player.combineNew.typeCombine) {
            case NANG_CAP_SAO_PHA_LE:
            case DANH_BONG_SAO_PHA_LE:
            case CUONG_HOA_LO_SAO_PHA_LE:
            case TAO_DA_HEMATILE:
                showCrystalRecipe(player);
                break;
            case GO_SAO_PHA_LE_10:
                showRemoveTenthCrystal(player);
                break;
            case EP_SAO_TRANG_BI:
                if (player.combineNew.itemsCombine.size() == 2) {
                    Item trangBi = null;
                    Item daPhaLe = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (isTrangBiPhaLeHoa(item)) {
                            trangBi = item;
                        } else if (isDaPhaLe(item)) {
                            daPhaLe = item;
                        }
                    }
                    int star = 0; // sao pha lê đã ép
                    int starEmpty = 0; // lỗ sao pha lê
                    if (trangBi != null && daPhaLe != null) {
                        for (ItemOption io : trangBi.itemOptions) {
                            if (io.optionTemplate.id == 102) {
                                star = io.param;
                            } else if (io.optionTemplate.id == 107) {
                                starEmpty = io.param;
                            }
                        }
                        if (star >= 0 && starEmpty <= MAX_STAR_ITEM && star < starEmpty
                                && canSocketCrystal(trangBi, daPhaLe, star)) {
                            player.combineNew.gemCombine = getGemEpSao(star);
                            String npcSay = trangBi.template.name + "\n|2|";
                            for (ItemOption io : trangBi.itemOptions) {
                                if (io.optionTemplate.id != 102) {
                                    npcSay += io.getOptionString() + "\n";
                                }
                            }
                            if (daPhaLe.template.type == 30) {
                                for (ItemOption io : daPhaLe.itemOptions) {
                                    npcSay += "|7|" + io.getOptionString() + "\n";
                                }
                            } else {
                                npcSay += "|7|" + ItemService.gI().getItemOptionTemplate(getOptionDaPhaLe(daPhaLe)).name
                                        .replaceAll("#", getParamDaPhaLe(daPhaLe) + "") + "\n";
                            }
                            npcSay += "|1|Cần " + Util.numberToMoney(player.combineNew.gemCombine) + " ngọc";
                            baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                    "Nâng cấp\ncần " + player.combineNew.gemCombine + " ngọc");

                        } else {
                            this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                    "Kiểm tra ô trống và loại viên khảm.\n7 ô đầu khảm như bình thường.\n"
                                    + "Ô 8–9: cường hóa rồi khảm SPL lấp lánh hoặc Ngọc Rồng thường. Ô 10: Ngọc Rồng Xanh hoặc SPL Ánh Kim.\n"
                                    + "SPL cấp 2 mới cần đánh bóng trước; SPL lấp lánh dùng ở ô 8–9.", "Đóng");
                        }
                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Cần 1 trang bị có lỗ sao pha lê và 1 loại đá pha lê để ép vào", "Đóng");
                    }
                } else {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Cần 1 trang bị có lỗ sao pha lê và 1 loại đá pha lê để ép vào", "Đóng");
                }
                break;
            case PHA_LE_HOA_TRANG_BI:
                if (player.combineNew.itemsCombine.size() == 1) {
                    Item item = player.combineNew.itemsCombine.get(0);
                    if (isTrangBiPhaLeHoa(item)) {
                        int star = 0;
                        for (ItemOption io : item.itemOptions) {
                            if (io.optionTemplate.id == 107) {
                                star = io.param;
                                break;
                            }
                        }
                        if (star >= 0 && star < MAX_STAR_ITEM) {
                            player.combineNew.goldCombine = getGoldPhaLeHoa(star);
                            player.combineNew.gemCombine = getGemPhaLeHoa(star);
                            player.combineNew.ratioCombine = getRatioPhaLeHoa(star);

                            String npcSay = "|2|" + item.template.name + "\n";
                            for (ItemOption io : item.itemOptions) {
                                if (io.optionTemplate.id != 102 && io.optionTemplate.id != 107) {
                                    npcSay += "|0|" + io.getOptionString() + "\n";
                                }
                                if (io.optionTemplate.id == 107) {
                                    npcSay += "|1|" + io.getOptionString() + "\n";
                                }
                            }
                            npcSay += "|2|Tỉ lệ thành công: " + (player.combineNew.ratioCombine / 4) + "%" + "\n";
                            npcSay += "|2|Cần " + Util.numberToMoney(player.combineNew.goldCombine) + " vàng";

                            baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                    "Nâng cấp x100\n" + player.combineNew.gemCombine + " ngọc/lần",
                                    "Nâng cấp x10\n" + player.combineNew.gemCombine + " ngọc/lần",
                                    "Nâng cấp\n" + player.combineNew.gemCombine + " ngọc",
                                    "Từ chối");

                        } else {
                            this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                    "Vật phẩm đã đạt tối đa sao pha lê", "Đóng");
                        }
                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Vật phẩm này không thể đục lỗ",
                                "Đóng");
                    }
                } else {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Hãy hãy chọn 1 vật phẩm để pha lê hóa",
                            "Đóng");
                }
                break;
            case CHE_TAO_DO_THIEN_SU:
                if (player.combineNew.itemsCombine.size() == 0) {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Hãy đưa ta 2 món Hủy Diệt bất kì và 1 món Thần Linh cùng loại", "Đóng");
                    return;
                }
                if (player.combineNew.itemsCombine.size() == 3) {
                    if (player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.isCongThuc() && item.quantity >= 99)
                            .count() < 1) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Thiếu mảnh Công thức hoặc số lượng không đủ", "Đóng");
                        return;
                    }
                    if (player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 1311 && item.quantity >= 99)
                            .count() < 1) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Thiếu Đá Thiên Sứ hoặc số lượng không đủ", "Đóng");
                        return;
                    }
                    if (player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.isManhTS() && item.quantity >= 999)
                            .count() < 1) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu mảnh thiên sứ", "Đóng");
                        return;
                    }

                    String npcSay = "|2|Con Có chắc chắn Nâng cấp Không ?\n"
                            + "|1|Cần " + Util.numberToMoney(COST) + " vàng";

                    if (player.inventory.gold < COST) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Hết tiền rồi\nẢo ít thôi con",
                                "Đóng");
                        return;
                    }
                    this.baHatMit.createOtherMenu(player, ConstNpc.MENU_NANG_CAP_DO_TS,
                            npcSay, "Nâng cấp\n" + Util.numberToMoney(COST) + " vàng", "Từ chối");
                } else {
                    if (player.combineNew.itemsCombine.size() > 3) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cất đi con ta không thèm", "Đóng");
                        return;
                    }
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Còn thiếu nguyên liệu để nâng cấp hãy quay lại sau", "Đóng");
                }
                break;

            // START _ SÁCH TUYỆT KỸ //
            case GIAM_DINH_SACH:
                if (player.combineNew.itemsCombine.size() == 2) {
                    Item sachTuyetKy = null;
                    Item buaGiamDinh = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (issachTuyetKy(item)) {
                            sachTuyetKy = item;
                        } else if (item.template.behaviorId() == 1283) {
                            buaGiamDinh = item;
                        }
                    }
                    if (sachTuyetKy != null && buaGiamDinh != null) {

                        String npcSay = "|1|" + sachTuyetKy.getName() + "\n";
                        npcSay += "|2|" + buaGiamDinh.getName() + " " + buaGiamDinh.quantity + "/1";
                        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                "Giám định", "Từ chối");
                    } else {
                        Service.getInstance().sendThongBaoOK(player, "Cần Sách Tuyệt Kỹ và bùa giám định");
                        return;
                    }
                } else {
                    Service.getInstance().sendThongBaoOK(player, "Cần Sách Tuyệt Kỹ và bùa giám định");
                    return;
                }
                break;

            case CHUYEN_HOA_BANG_VANG:
            case CHUYEN_HOA_BANG_NGOC: {
                boolean gems = player.combineNew.typeCombine == CHUYEN_HOA_BANG_NGOC;
                Item reward = transferResult(player, gems);
                if (reward == null) {
                    baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Cần trang bị gốc từ +4 và trang bị thần linh chưa nâng cấp, chưa pha lê hóa cùng loại và hành tinh", "Đóng");
                    break;
                }
                String text = "|2|Sau khi chuyển hóa: " + reward.template.name + "\n";
                for (ItemOption option : reward.itemOptions) text += option.getOptionString() + "\n";
                text += gems ? "Cần 5000 ngọc" : "Cần 2 tỷ vàng";
                baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, text, "Chuyển hóa", "Từ chối");
                break;
            }

            case TAY_SACH:
                if (player.combineNew.itemsCombine.size() == 1) {
                    Item sachTuyetKy = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (issachTuyetKy(item)) {
                            sachTuyetKy = item;
                        }
                    }
                    if (sachTuyetKy != null) {
                        String npcSay = "|2|Tẩy Sách Tuyệt Kỹ";
                        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                "Đồng ý", "Từ chối");
                    } else {
                        Service.getInstance().sendThongBaoOK(player, "Cần Sách Tuyệt Kỹ để tẩy");
                        return;
                    }
                } else {
                    Service.getInstance().sendThongBaoOK(player, "Cần Sách Tuyệt Kỹ để tẩy");
                    return;
                }
                break;

            case NANG_CAP_SACH_TUYET_KY:
                if (player.combineNew.itemsCombine.size() == 2) {
                    Item sachTuyetKy = null;
                    Item kimBamGiay = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (issachTuyetKy(item)
                                && (item.template.behaviorId() == 1285 || item.template.behaviorId() == 1287 || item.template.behaviorId() == 1289)) {
                            sachTuyetKy = item;
                        } else if (item.template.behaviorId() == 1282) {
                            kimBamGiay = item;
                        }
                    }
                    if (sachTuyetKy != null && kimBamGiay != null) {
                        String npcSay = "|2|Nâng cấp sách tuyệt kỹ\n";
                        npcSay += "Cần 10 Kìm bấm giấy\n"
                                + "Tỉ lệ thành công: 10%\n"
                                + "Nâng cấp thất bại sẽ mất 10 Kìm bấm giấy";
                        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                "Nâng cấp", "Từ chối");
                    } else {
                        Service.getInstance().sendThongBaoOK(player, "Cần Sách Tuyệt Kỹ 1 và 10 Kìm bấm giấy.");
                        return;
                    }
                } else {
                    Service.getInstance().sendThongBaoOK(player, "Cần Sách Tuyệt Kỹ 1 và 10 Kìm bấm giấy.");
                    return;
                }
                break;
            case PHUC_HOI_SACH:
                if (player.combineNew.itemsCombine.size() == 1) {
                    Item sachTuyetKy = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (issachTuyetKy(item)) {
                            sachTuyetKy = item;
                        }
                    }
                    if (sachTuyetKy != null) {
                        String npcSay = "|2|Phục hồi " + sachTuyetKy.getName() + "\n"
                                + "Cần 10 cuốn sách cũ\n"
                                + "Phí phục hồi 10 triệu vàng";
                        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                "Đồng ý", "Từ chối");
                    } else {
                        Service.getInstance().sendThongBaoOK(player, "Không tìm thấy vật phẩm");
                        return;
                    }
                } else {
                    Service.getInstance().sendThongBaoOK(player, "Không tìm thấy vật phẩm");
                    return;
                }
                break;
            case PHAN_RA_SACH:
                if (player.combineNew.itemsCombine.size() == 1) {
                    Item sachTuyetKy = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (issachTuyetKy(item)) {
                            sachTuyetKy = item;
                        }
                    }
                    if (sachTuyetKy != null) {
                        String npcSay = "|2|Phân rã sách\n"
                                + "Nhận lại 5 cuốn sách cũ\n"
                                + "Phí rã 10 triệu vàng";
                        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                "Đồng ý", "Từ chối");
                    } else {
                        Service.getInstance().sendThongBaoOK(player, "Không tìm thấy vật phẩm");
                        return;
                    }
                } else {
                    Service.getInstance().sendThongBaoOK(player, "Không tìm thấy vật phẩm");
                    return;
                }
                break;

            // END _ SÁCH TUYỆT KỸ //
            case NHAP_NGOC_RONG:
                if (player.combineNew.itemsCombine.size() == 1) {
                    Item source = player.combineNew.itemsCombine.get(0);
                    int id = source.template.behaviorId();
                    if (source.quantity >= 7 && (id >= 14 && id <= 20 || id == 926)) {
                        int target = id == 14 || id == 926 ? 925 : id - 1;
                        String text = "Biến 7 " + source.template.name + " thành 1 " + ItemService.gI().getLegacyTemplate(target).name;
                        if (id == 14 || id == 926) text += "\nCần 500 triệu vàng";
                        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, text, "Làm phép", "Từ chối");
                        break;
                    }
                }
                baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cần 7 viên ngọc rồng cùng loại", "Đóng");
                break;
            case NANG_CAP_BONG_TAI:
                if (player.combineNew.itemsCombine.size() == 2) {
                    Item bongtai = null;
                    Item manhvobt = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (checkBongTaiNangCap(item)) {
                            bongtai = item;
                        } else if (item.template.behaviorId() == 933) {
                            manhvobt = item;
                        }
                    }

                    if (bongtai != null && manhvobt != null) {
                        int level = 0;
                        for (ItemOption io : bongtai.itemOptions) {
                            if (io.optionTemplate.id == 72) {
                                level = io.param;
                                break;
                            }
                        }
                        int lvbt = lvbt(bongtai);
                        int countmvbt = 9999;
                        player.combineNew.goldCombine = 5_000_000;
                        player.combineNew.gemCombine = 20;
                        player.combineNew.ratioCombine = 50;

                        int soluongMVBT = 0;
                        for (ItemOption io : manhvobt.itemOptions) {
                            if (io.optionTemplate.id == 31) {
                                soluongMVBT = io.param;
                                break;
                            }
                        }

                        String npcSay = "|2|Bông tai Porata [+2]\n";
                        for (ItemOption io : bongtai.itemOptions) {
                            npcSay += io.getOptionString() + "\n";
                        }
                        npcSay += "Tỉ lệ thành công: 50%" + "\n";
                        if (soluongMVBT < countmvbt) {
                            npcSay += "|7|Cần 9999 Mảnh vỡ bông tai\n";
                        } else {
                            npcSay += "Cần 9999 Mảnh vỡ bông tai\n";
                        }
                        if (player.inventory.gold <= player.combineNew.goldCombine) {
                            npcSay += "|7|Cần 5 Tr vàng\n";
                        } else {
                            npcSay += "|2|Cần 5 Tr vàng\n";
                        }
                        if (player.inventory.gem <= player.combineNew.gemCombine) {
                            npcSay += "|7|Cần 20 ngọc\n";
                        } else {
                            npcSay += "|2|Cần 20 ngọc\n";
                        }
                        npcSay += "|7|Thất bại -99 mảnh vỡ bông tai";

                        if (soluongMVBT >= countmvbt) {
                            if (player.combineNew.goldCombine <= player.inventory.gold) {
                                if (player.combineNew.gemCombine <= player.inventory.gem) {
                                    baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                            "Nâng cấp\n5 Tr vàng\n20 ngọc", "Từ chối");
                                } else {
                                    baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                                }
                            } else {
                                baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                            }
                        } else {
                            baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                        }
                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Cần 1 bông tai Porata và 9999 Mảnh vỡ bông tai", "Đóng");
                    }
                } else {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Cần 1 bông tai Porata và 9999 Mảnh vỡ bông tai", "Đóng");
                }
                break;
            case MO_CHI_SO_BONG_TAI:
                if (player.combineNew.itemsCombine.size() == 3) {
                    Item bongTai = null;
                    Item manhHon = null;
                    Item daXanhLam = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (item.template.behaviorId() == 921) {
                            bongTai = item;
                        } else if (item.template.behaviorId() == 934) {
                            manhHon = item;
                        } else if (item.template.behaviorId() == 935) {
                            daXanhLam = item;
                        }
                    }
                    if (bongTai != null && manhHon != null && daXanhLam != null && manhHon.quantity >= 99) {

                        player.combineNew.gemCombine = Gem_MOCS_BONG_TAI;
                        player.combineNew.ratioCombine = RATIO_NANG_CAP;

                        String npcSay = "|2|Bông tai Porata [+2]\n";

                        npcSay += "\n";

                        npcSay += "Tỉ lệ thành công: " + RATIO_NANG_CAP + "%\n";
                        if (manhHon.quantity < 99) {
                            npcSay += "|7|Cần 99 Mảnh hồn bông tai\n";
                        } else {
                            npcSay += "Cần 99 Mảnh hồn bông tai\n";
                        }
                        npcSay += "|2|Cần 1 Đá xanh lam\n";
                        if (player.inventory.gem < 250) {
                            npcSay += "|7|Cần 250 ngọc\n";
                        } else {
                            npcSay += "Cần 250 ngọc\n";
                        }
                        npcSay += "|1|+1 Chỉ số ngẫu nhiên\n";
                        if (player.combineNew.gemCombine <= player.inventory.gem) {
                            baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                    "Nâng cấp\n" + player.combineNew.gemCombine + " ngọc", "Từ chối");
                        } else {
                            baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                        }
                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Cần 1 Bông tai Porata cấp 2 hoặc 3, X99 Mảnh hồn bông tai và 1 Đá xanh lam", "Đóng");
                    }
                } else {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Cần 1 Bông tai Porata cấp 2 hoặc 3, X99 Mảnh hồn bông tai và 1 Đá xanh lam", "Đóng");
                }
                break;
            case NANG_CAP_SKH:
                if (player.combineNew.itemsCombine.size() == 3) {
                    Item isItemSKH = null;
                    Item isItemThanLinh = null;
                    Item daNangCap = null;

                    int levelTrangBi = 0;
                    player.combineNew.goldCombine = 2_000_000_000;
                    int goldCombie = player.combineNew.goldCombine;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (isHuyDiet(item)) {
                            isItemThanLinh = item;
                        }
                        if (item.template.behaviorId() == 1314) {
                            daNangCap = item;
                        }
                        for (int i = 0; i < item.itemOptions.size(); i++) {
                            for (int option = 127; option <= 135; option++) {
                                if (checkHaveOption(item, i, option)) {
                                    isItemSKH = item;
                                    break;
                                }
                            }
                        }
                    }
                    if (isItemSKH != null) {
                        for (ItemOption io : isItemSKH.itemOptions) {
                            for (int option = 127; option <= 135; option++) {
                                if (io.optionTemplate.id == option) {
                                    levelTrangBi = io.param;
                                }
                            }
                        }
                    }
                    if (levelTrangBi >= 10) {
                        Service.getInstance().sendThongBaoOK(player, "SKH đã đạt level tối đa");
                        return;
                    }
                    if (daNangCap != null && isItemThanLinh != null && isItemSKH != null) {
                        String npcSay = "Vật phẩm SKH được nâng cấp: " + isItemSKH.getName() + "\n";
                        npcSay += "\n|1|Sau khi nâng cấp SKH sẽ được tăng 10% chỉ số kích hoạt\n";
                        npcSay += "\n|2|Tỷ lệ thành công: 50%";
                        npcSay += "\n|2|Cần " + Util.numberToMoney(goldCombie) + " vàng";
                        npcSay += "\n|7|Thất bại sẽ mất đồ Huỷ Diệt và 2 tỷ vàng";

                        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay, "Nâng cấp", "Từ chối");
                    } else {
                        Service.getInstance().sendThongBaoOK(player,
                                "Cần một món Huỷ Diệt, Đá nâng cấp kích hoạt và một món kích hoạt");
                        return;
                    }
                } else {
                    Service.getInstance().sendThongBaoOK(player,
                            "Cần một món Huỷ Diệt, Đá nâng cấp kích hoạt và một món kích hoạt");
                    return;
                }
                break;

            case NANG_CAP_DO_TL: {
                List<Item> items = player.combineNew.itemsCombine;
                if (items.isEmpty()) {
                    baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Hãy đưa ta 3 món thần linh, ta sẽ cho 1 món huỷ diệt tương ứng", "Đóng");
                    return;
                }

                if (items.size() == 3) {
                    long dtlCount = items.stream().filter(item -> item.isNotNullItem() && item.isDTL()).count();

                    if (dtlCount != 3) {
                        baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu đồ thần linh rồi", "Đóng");
                        return;
                    }

                    if (player.inventory.gold < COST_NANG_CAP_DO_TL) {
                        baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Hết tiền rồi\nẢo ít thôi con", "Đóng");
                        return;
                    }

                    String typeName = items.stream().filter(Item::isDTL).findFirst().get().typeName();
                    String npcSay = "|2|Con có muốn đổi các món nguyên liệu ?\n|7|Nhận được " + typeName
                            + " Huỷ diệt tương ứng\n"
                            + "|1|Cần " + Util.numberToMoney(COST_NANG_CAP_DO_TL) + " vàng";

                    baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE,
                            npcSay, "Nâng cấp \nCần " + Util.numberToMoney(COST_NANG_CAP_DO_TL) + " Vàng", "Từ chối");
                    return;
                }

                if (items.size() > 1) {
                    baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Nguyên liệu không phù hợp", "Đóng");
                } else {
                    baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Còn thiếu nguyên liệu để nâng cấp hãy quay lại sau", "Đóng");
                }
            }
                break;

            case NANG_CAP_VAT_PHAM:
                if (player.combineNew.itemsCombine.size() >= 2 && player.combineNew.itemsCombine.size() < 4) {
                    if (player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.type < 5).count() < 1) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu đồ nâng cấp", "Đóng");
                        break;
                    }
                    if (player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.type == 14).count() < 1) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu đá nâng cấp", "Đóng");
                        break;
                    }
                    if (player.combineNew.itemsCombine.size() == 3 && player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 987).count() < 1) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu đồ nâng cấp", "Đóng");
                        break;
                    }
                    Item itemDo = null;
                    Item itemDNC = null;
                    Item itemDBV = null;
                    for (int j = 0; j < player.combineNew.itemsCombine.size(); j++) {
                        if (player.combineNew.itemsCombine.get(j).isNotNullItem()) {
                            if (player.combineNew.itemsCombine.size() == 3
                                    && player.combineNew.itemsCombine.get(j).template.behaviorId() == 987) {
                                itemDBV = player.combineNew.itemsCombine.get(j);
                                continue;
                            }
                            if (player.combineNew.itemsCombine.get(j).template.type < 5) {
                                itemDo = player.combineNew.itemsCombine.get(j);
                            } else {
                                itemDNC = player.combineNew.itemsCombine.get(j);
                            }
                        }
                    }
                    if (isCoupleItemNangCapCheck(itemDo, itemDNC)) {
                        int level = 0;
                        for (ItemOption io : itemDo.itemOptions) {
                            if (io.optionTemplate.id == 72) {
                                level = io.param;
                                break;
                            }
                        }
                        if (counter(itemDo, 72, MAX_LEVEL_ITEM) >= 0 && level < MAX_LEVEL_ITEM && upgradeStat(itemDo) != null) {
                            player.combineNew.goldCombine = getGoldNangCapDo(level);
                            player.combineNew.ratioCombine = (float) getTileNangCapDo(level);
                            player.combineNew.countDaNangCap = getCountDaNangCapDo(level);
                            player.combineNew.countDaBaoVe = (short) getCountDaBaoVe(level);
                            String npcSay = "|2|Hiện tại " + itemDo.template.name + " (+" + level + ")\n|0|";
                            for (ItemOption io : itemDo.itemOptions) {
                                if (io.optionTemplate.id != 72) {
                                    npcSay += io.getOptionString() + "\n";
                                }
                            }
                            String option = null;
                            int param = 0;
                            for (ItemOption io : itemDo.itemOptions) {
                                if (io.optionTemplate.id == 47
                                        || io.optionTemplate.id == 6
                                        || io.optionTemplate.id == 0
                                        || io.optionTemplate.id == 7
                                        || io.optionTemplate.id == 14
                                        || io.optionTemplate.id == 22
                                        || io.optionTemplate.id == 23) {
                                    option = io.optionTemplate.name;
                                    param = (int)Math.min(Integer.MAX_VALUE, (long)io.param + (io.optionTemplate.id == 14 ? 1 : (long)io.param * 10 / 100));
                                    break;
                                }
                            }
                            npcSay += "|2|Sau khi nâng cấp (+" + (level + 1) + ")\n|7|"
                                    + option.replaceAll("#", String.valueOf(param))
                                    + "\n|7|Tỉ lệ thành công: " + player.combineNew.ratioCombine + "%\n"
                                    + (player.combineNew.countDaNangCap > itemDNC.quantity ? "|7|" : "|1|")
                                    + "Cần " + player.combineNew.countDaNangCap + " " + itemDNC.template.name
                                    + "\n" + (player.combineNew.goldCombine > player.inventory.gold ? "|7|" : "|1|")
                                    + "Cần " + Util.numberToMoney(player.combineNew.goldCombine) + " vàng";

                            String daNPC = player.combineNew.itemsCombine.size() == 3 && itemDBV != null
                                    ? String.format("\nCần tốn %s đá bảo vệ", player.combineNew.countDaBaoVe)
                                    : "";
                            if ((level == 2 || level == 4 || level == 6)
                                    && !(player.combineNew.itemsCombine.size() == 3 && itemDBV != null)) {
                                npcSay += "\nNếu thất bại sẽ rớt xuống (+" + (level - 1) + ")";
                            }
                            if (player.combineNew.countDaNangCap > itemDNC.quantity) {
                                this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                        npcSay, "Còn thiếu\n" + (player.combineNew.countDaNangCap - itemDNC.quantity)
                                                + " " + itemDNC.template.name);
                            } else if (player.combineNew.goldCombine > player.inventory.gold) {
                                this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                        npcSay,
                                        "Còn thiếu\n"
                                                + Util.numberToMoney(
                                                        (player.combineNew.goldCombine - player.inventory.gold))
                                                + " vàng");
                            } else if (player.combineNew.itemsCombine.size() == 3 && Objects.nonNull(itemDBV)
                                    && itemDBV.quantity < player.combineNew.countDaBaoVe) {
                                this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                        npcSay, "Còn thiếu\n" + (player.combineNew.countDaBaoVe - itemDBV.quantity)
                                                + " đá bảo vệ");
                            } else {
                                this.baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE,
                                        npcSay, "Nâng cấp\n" + Util.numberToMoney(player.combineNew.goldCombine)
                                                + " vàng" + daNPC,
                                        "Từ chối");
                            }
                        } else {
                            this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                    "Trang bị của ngươi đã đạt cấp tối đa", "Đóng");
                        }
                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Hãy chọn 1 trang bị và 1 loại đá nâng cấp", "Đóng");
                    }
                } else {
                    if (player.combineNew.itemsCombine.size() > 3) {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cất đi con ta không thèm", "Đóng");
                        break;
                    }
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Hãy chọn 1 trang bị và 1 loại đá nâng cấp", "Đóng");
                }
                break;
            case DOI_VE_HUY_DIET:
                if (player.combineNew.itemsCombine.size() == 1) {
                    Item item = player.combineNew.itemsCombine.get(0);
                    if (item.isNotNullItem() && item.template.behaviorId() >= 555 && item.template.behaviorId() <= 567) {
                        String ticketName = "Vé đổi " + (item.template.type == 0 ? "áo"
                                : item.template.type == 1 ? "quần"
                                        : item.template.type == 2 ? "găng" : item.template.type == 3 ? "giày" : "nhẫn")
                                + " hủy diệt";
                        String npcSay = "|6|Ngươi có chắc chắn muốn đổi\n|7|" + item.template.name + "\n";
                        for (ItemOption io : item.itemOptions) {
                            npcSay += "|2|" + io.getOptionString() + "\n";
                        }
                        npcSay += "|6|Lấy\n|7|" + ticketName + "\n|6|Với giá "
                                + Util.numberToMoney(COST_DOI_VE_DOI_DO_HUY_DIET) + " vàng không?";
                        if (player.inventory.gold >= COST_DOI_VE_DOI_DO_HUY_DIET) {
                            this.baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay, "Đổi",
                                    "Từ chối");
                        } else {
                            this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Còn thiếu\n"
                                    + Util.numberToMoney(COST_DOI_VE_DOI_DO_HUY_DIET - player.inventory.gold) + " vàng",
                                    "Đóng");
                        }

                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Hãy chọn 1 trang bị thần linh ngươi muốn trao đổi", "Đóng");
                    }
                } else {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Hãy chọn 1 trang bị thần linh ngươi muốn trao đổi", "Đóng");
                }
                break;
            case DOI_HOP_QUA_HALLOWEEN:
                if (player.combineNew.itemsCombine.size() == 5) {
                    Item bikiep = player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 590).findFirst().orElse(null);
                    Item vpsk1 = player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 2138).findFirst().orElse(null);
                    Item vpsk2 = player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 900).findFirst().orElse(null);
                    Item vpsk3 = player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 903).findFirst().orElse(null);
                    Item vpsk4 = player.combineNew.itemsCombine.stream()
                            .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 899).findFirst().orElse(null);
                    // Item dhd = player.combineNew.itemsCombine.stream().filter(item ->
                    // item.isNotNullItem() && item.template.id >= 650 && item.template.id <=
                    // 662).findFirst().orElse(null);

                    if (bikiep == null || bikiep.quantity < 999) {
                        this.obito.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Ngươi còn thiếu bí kiếp", "OK");
                        return;
                    }

                    if (vpsk1 == null || vpsk1.quantity < 99) {
                        this.obito.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Ngươi còn thiếu bí ngô", "OK");
                        return;
                    }

                    if (vpsk2 == null || vpsk2.quantity < 99) {
                        this.obito.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Ngươi còn thiếu súp bí hắc ám", "OK");
                        return;
                    }

                    if (vpsk3 == null || vpsk3.quantity < 10) {
                        this.obito.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Ngươi còn thiếu Hamburger sâu", "OK");
                        return;
                    }
                    if (vpsk4 == null || vpsk4.quantity < 30) {
                        this.obito.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Ngươi còn thiếu kẹo 1 mắt", "OK");
                        return;
                    }
                    // if (dhd == null || dhd.quantity < 1) {
                    // this.obito.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Ngươi còn thiếu một
                    // món đồ hủy diệt", "OK");
                    // return;
                    // }

                    String npcSay = "|7| Ngươi có muốn đổi hộp quà Halloween ";
                    npcSay += "\n|2|Cần " + Util.numberToMoney(COST_DAP_DO_KICH_HOAT) + " vàng";
                    if (player.inventory.gold >= COST_DAP_DO_KICH_HOAT) {
                        this.obito.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                "Cần " + Util.numberToMoney(COST_DAP_DO_KICH_HOAT) + " vàng");
                    } else {
                        this.obito.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay,
                                "Còn thiếu\n" + Util.numberToMoney(player.inventory.gold - COST_DAP_DO_KICH_HOAT)
                                        + " vàng");
                    }
                } else {
                    this.obito.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu vật phảm", "OK");
                }
                break;

            case DAP_SET_KICH_HOAT:
                if (player.combineNew.itemsCombine.size() == 1 || player.combineNew.itemsCombine.size() == 2) {
                    Item dhd = null, dtl = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (item.isNotNullItem()) {
                            if (item.template.behaviorId() >= 650 && item.template.behaviorId() <= 662) {
                                dhd = item;
                            } else if (item.template.behaviorId() >= 555 && item.template.behaviorId() <= 567) {
                                dtl = item;
                            }
                        }
                    }
                    if (dhd != null) {
                        String npcSay = "|6|" + dhd.template.name + "\n";
                        for (ItemOption io : dhd.itemOptions) {
                            npcSay += "|2|" + io.getOptionString() + "\n";
                        }
                        if (dtl != null) {
                            npcSay += "|6|" + dtl.template.name + "\n";
                            for (ItemOption io : dtl.itemOptions) {
                                npcSay += "|2|" + io.getOptionString() + "\n";
                            }
                        }
                        npcSay += "Ngươi có muốn chuyển hóa thành\n";
                        npcSay += "|1|" + getNameItemC0(dhd.template.gender, dhd.template.type)
                                + " (ngẫu nhiên kích hoạt)\n|7|Tỉ lệ thành công " + (dtl != null ? "100%" : "40%")
                                + "\n|2|Cần " + Util.numberToMoney(COST_DAP_DO_KICH_HOAT) + " vàng";
                        if (player.inventory.gold >= COST_DAP_DO_KICH_HOAT) {
                            this.baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                    "Cần " + Util.numberToMoney(COST_DAP_DO_KICH_HOAT) + " vàng");
                        } else {
                            this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Còn thiếu\n"
                                    + Util.numberToMoney(player.inventory.gold - COST_DAP_DO_KICH_HOAT) + " vàng");
                        }
                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Ta cần 1 món đồ hủy diệt của ngươi để có thể chuyển hóa 1", "Đóng");
                    }
                } else {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Ta cần 1 món đồ hủy diệt của ngươi để có thể chuyển hóa 2", "Đóng");
                }
                break;
            // case DOI_MANH_KICH_HOAT:
            // if (player.combineNew.itemsCombine.size() == 2 ||
            // player.combineNew.itemsCombine.size() == 3) {
            // Item nr1s = null, doThan = null, buaBaoVe = null;
            // for (Item it : player.combineNew.itemsCombine) {
            // if (it.template.id == 14) {
            // nr1s = it;
            // } else if (it.template.id == 2010) {
            // buaBaoVe = it;
            // } else if (it.template.id >= 555 && it.template.id <= 567) {
            // doThan = it;
            // }
            // }
            //
            // if (nr1s != null && doThan != null) {
            // int tile = 50;
            // String npcSay = "|6|Ngươi có muốn trao đổi\n|7|" + nr1s.template.name +
            // "\n|7|" + doThan.template.name
            // + "\n";
            // for (ItemOption io : doThan.itemOptions) {
            // npcSay += "|2|" + io.getOptionString() + "\n";
            // }
            // if (buaBaoVe != null) {
            // tile = 100;
            // npcSay += buaBaoVe.template.name
            // + "\n";
            // for (ItemOption io : buaBaoVe.itemOptions) {
            // npcSay += "|2|" + io.getOptionString() + "\n";
            // }
            // }
            //
            // npcSay += "|6|Lấy\n|7|Mảnh kích hoạt\n"
            // + "|1|Tỉ lệ " + tile + "%\n"
            // + "|6|Với giá " + Util.numberToMoney(COST_DOI_MANH_KICH_HOAT) + " vàng
            // không?";
            // if (player.inventory.gold >= COST_DOI_MANH_KICH_HOAT) {
            // this.baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE,
            // npcSay, "Đổi", "Từ chối");
            // } else {
            // this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
            // npcSay, "Còn thiếu\n"
            // + Util.numberToMoney(COST_DOI_MANH_KICH_HOAT - player.inventory.gold) + "
            // vàng", "Đóng");
            // }
            // } else {
            // this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Hãy chọn 1 trang
            // bị thần linh và 1 viên ngọc rồng 1 sao", "Đóng");
            // }
            // } else {
            // this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Hãy chọn 1 trang
            // bị thần linh và 1 viên ngọc rồng 1 sao", "Đóng");
            // }
            // break;
            case DAP_SET_KICH_HOAT_CAO_CAP: {
                if (player.combineNew.itemsCombine.size() == 2) {
                    List<Item> items = player.combineNew.itemsCombine;
                    boolean allAreDestroyClothes = items.stream().allMatch(it -> isDestroyClothes(it.template.id));

                    if (allAreDestroyClothes) {
                        String npcSay = items.stream()
                                .map(it -> "|1|" + it.template.name)
                                .collect(Collectors.joining("\n"));
                        npcSay += "\nNgươi có muốn chuyển hóa thành\n";
                        npcSay += "|7|" + getTypeTrangBi(items.get(0).template.type)
                                + " cấp bậc ngẫu nhiên (set kích hoạt ngẫu nhiên)\n|2|Cần "
                                + Util.numberToMoney(COST_DAP_DO_KICH_HOAT) + " vàng";

                        if (player.inventory.gold >= COST_DAP_DO_KICH_HOAT) {
                            this.baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                    "Cần " + Util.numberToMoney(COST_DAP_DO_KICH_HOAT) + " vàng");
                        } else {
                            long thieu = COST_DAP_DO_KICH_HOAT - player.inventory.gold;
                            this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay,
                                    "Còn thiếu\n" + Util.numberToMoney(thieu) + " vàng");
                        }
                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Cần đủ 2 món đồ hủy diệt để chuyển hóa!", "Đóng");
                    }
                } else {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Cần đúng 2 món đồ hủy diệt để chuyển hóa!", "Đóng");
                }
            }
                break;
            case GIA_HAN_CAI_TRANG:
                if (player.combineNew.itemsCombine.size() == 2) {
                    Item caitrang = null, vegiahan = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        if (item.isNotNullItem()) {
                            if (item.template.type == 5) {
                                caitrang = item;
                            } else if (item.template.behaviorId() == 2022) {
                                vegiahan = item;
                            }
                        }
                    }
                    int expiredDate = 0;
                    boolean canBeExtend = true;
                    if (caitrang != null && vegiahan != null) {
                        for (ItemOption io : caitrang.itemOptions) {
                            if (io.optionTemplate.id == 93) {
                                expiredDate = io.param;
                            }
                            if (io.optionTemplate.id == 199) {
                                canBeExtend = false;
                            }
                        }
                        if (canBeExtend) {
                            if (expiredDate > 0) {
                                String npcSay = "|2|" + caitrang.template.name + "\n"
                                        + "Sau khi gia hạn +1 ngày \n Tỷ lệ thành công: 100% \n" + "|7|Cần 500tr vàng";
                                if (player.inventory.gold >= COST_GIA_HAN_CAI_TRANG) {
                                    this.baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                                            "Gia hạn");
                                } else {
                                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay,
                                            "Còn thiếu\n"
                                                    + Util.numberToMoney(player.inventory.gold - COST_GIA_HAN_CAI_TRANG)
                                                    + " vàng");
                                }
                            } else {
                                this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                        "Cần cải trang có hạn sử dụng và thẻ gia hạn", "Đóng");
                            }
                        } else {
                            this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                    "Vật phẩm này không thể gia hạn", "Đóng");
                        }
                    } else {
                        this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Ta Cần cải trang có hạn sử dụng và thẻ gia hạn", "Đóng");
                    }
                } else {
                    this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Ta Cần cải trang có hạn sử dụng và thẻ gia hạn", "Đóng");
                }
                break;
            case NANG_CAP_DO_THIEN_SU:
                if (player.combineNew.itemsCombine.size() > 1) {
                    int ratioLuckyStone = 0, ratioRecipe = 0, ratioUpgradeStone = 0, countLuckyStone = 0,
                            countUpgradeStone = 0;
                    Item angelClothes = null;
                    Item craftingRecipe = null;
                    for (Item item : player.combineNew.itemsCombine) {
                        int id = item.template.behaviorId();
                        if (item.isNotNullItem()) {
                            if (isAngelClothes(id)) {
                                angelClothes = item;
                            } else if (isLuckyStone(id)) {
                                ratioLuckyStone += getRatioLuckyStone(id);
                                countLuckyStone++;
                            } else if (isUpgradeStone(id)) {
                                ratioUpgradeStone += getRatioUpgradeStone(id);
                                countUpgradeStone++;
                            } else if (isCraftingRecipe(id)) {
                                ratioRecipe += getRatioCraftingRecipe(id);
                                craftingRecipe = item;
                            }
                        }
                    }
                    if (angelClothes == null) {
                        return;
                    }
                    boolean canUpgrade = true;
                    for (ItemOption io : angelClothes.itemOptions) {
                        int optId = io.optionTemplate.id;
                        if (optId == 41) {
                            canUpgrade = false;
                        }
                    }
                    if (craftingRecipe == null || angelClothes.template.gender != craftingRecipe.template.gender) {
                        this.whis.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Vui lòng chọn đúng công thức chế tạo",
                                "Đóng");
                        return;
                    }
                    if (canUpgrade) {
                        if (craftingRecipe != null) {
                            if (countLuckyStone < 2 && countUpgradeStone < 2) {
                                int ratioTotal = (20 + ratioUpgradeStone + ratioRecipe);
                                int ratio = ratioTotal > 75 ? ratio = 75 : ratioTotal;
                                String npcSay = "|1| Nâng cấp " + angelClothes.template.name + "\n|7|";
                                npcSay += ratioRecipe > 0 ? " Công thức VIP (+" + ratioRecipe + "% tỉ lệ thành công)\n"
                                        : "";
                                npcSay += ratioUpgradeStone > 0
                                        ? "Đá nâng cấp cấp " + ratioUpgradeStone / 10 + " (+" + ratioUpgradeStone
                                                + "% tỉ lệ thành công)\n"
                                        : "";
                                npcSay += ratioLuckyStone > 0
                                        ? "Đá nâng may mắn cấp " + ratioLuckyStone / 10 + " (+" + ratioLuckyStone
                                                + "% tỉ lệ tối đa các chỉ số)\n"
                                        : "";
                                npcSay += "Tỉ lệ thành công: " + (ratio / 1.5f) + "%\n";
                                npcSay += "Phí nâng cấp: " + Util.numberToMoney(COST_DAP_DO_KICH_HOAT) + " vàng";
                                if (player.inventory.gold >= COST_DAP_DO_KICH_HOAT) {
                                    this.whis.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay, "Nâng cấp");
                                } else {
                                    this.whis.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay,
                                            "Còn thiếu\n"
                                                    + Util.numberToMoney(player.inventory.gold - COST_DAP_DO_KICH_HOAT)
                                                    + " vàng");
                                }
                            } else {
                                this.whis.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                        "Chỉ có thể sự dụng tối đa 1 loại nâng cấp và đá may mắn", "Đóng");
                            }
                        } else {
                            this.whis.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                    "Người cần ít nhất 1 trang bị thiên sứ và 1 công thức để có thể nâng cấp", "Đóng");
                        }
                    } else {
                        this.whis.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Mỗi vật phẩm chỉ có thể nâng cấp 1 lần", "Đóng");
                    }
                } else {
                    this.whis.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Người cần ít nhất 1 trang bị thiên sứ và 1 công thức để có thể nâng cấp", "Đóng");
                }
                break;
        }
    }

    /**
     * Bắt đầu đập đồ - điều hướng từng loại đập đồ
     *
     * @param player
     */
    public void startCombine(Player player, int select) {
        if (player == null || player.inventory == null || player.combineNew == null) return;
        synchronized (player) {
            CombineNew combine = player.combineNew;
            if (combine.preparedType != combine.typeCombine || combine.preparedItems.size() != combine.itemsCombine.size()
                    || combine.itemsCombine.isEmpty()) return;
            if ((combine.typeCombine == PHA_LE_HOA_TRANG_BI && (select < 0 || select > 2))
                    || (combine.typeCombine != PHA_LE_HOA_TRANG_BI && select != 0)) {
                combine.preparedType = -1; combine.preparedItems.clear();
                player.iDMark.setIndexMenu(ConstNpc.IGNORE_MENU); return;
            }
            for (int i = 0; i < combine.itemsCombine.size(); i++) {
                Item item = combine.itemsCombine.get(i);
                if (!player.inventory.itemsBag.contains(item) || item.quantity <= 0
                        || !InventoryService.gI().sameItem(item, combine.preparedItems.get(i))) {
                    combine.clearItemCombine(); combine.clearParamCombine();
                    player.iDMark.setIndexMenu(ConstNpc.IGNORE_MENU); return;
                }
            }
            if (!Util.canDoWithTime(combine.lastTimeCombine, TIME_COMBINE)) return;
            combine.preparedType = -1; combine.preparedItems.clear();
            try {
                executeCombine(player, select);
            } finally {
                player.iDMark.setIndexMenu(ConstNpc.IGNORE_MENU);
                combine.clearParamCombine();
                combine.lastTimeCombine = System.currentTimeMillis();
            }
        }
    }

    private void executeCombine(Player player, int select) {
        if (Util.canDoWithTime(player.combineNew.lastTimeCombine, TIME_COMBINE)) {
            switch (player.combineNew.typeCombine) {
                case NANG_CAP_SAO_PHA_LE:
                case DANH_BONG_SAO_PHA_LE:
                case CUONG_HOA_LO_SAO_PHA_LE:
                case TAO_DA_HEMATILE:
                    combineCrystal(player);
                    break;
                case GO_SAO_PHA_LE_10:
                    removeTenthCrystal(player);
                    break;
                case NANG_CAP_DO_TL:
                    nangCapThanLinhLenHuyDiet(player);
                    break;
                case EP_SAO_TRANG_BI:
                    epSaoTrangBi(player);
                    break;
                case PHA_LE_HOA_TRANG_BI:
                    switch (select) {
                        case 0:
                            phaLeHoaTrangBix100(player);
                            break;
                        case 1:
                            phaLeHoaTrangBix10(player);
                            break;
                        case 2:
                            phaLeHoaTrangBi(player);
                            break;
                    }
                    break;
                case NHAP_NGOC_RONG:
                    nhapNgocRong(player);
                    break;
                case NANG_CAP_VAT_PHAM:
                    nangCapVatPham(player);
                    break;
                case NANG_CAP_SKH:
                    nangCapSKH(player);
                    break;
                case DOI_VE_HUY_DIET:
                    doiVeHuyDiet(player);
                    break;
                case DOI_HOP_QUA_HALLOWEEN:
                    doihopquahalloween(player);
                    break;
                case DAP_SET_KICH_HOAT:
                    dapDoKichHoat(player);
                    break;

                case DAP_SET_KICH_HOAT_CAO_CAP:
                    dapDoKichHoatCaoCap(player);
                    break;
                case GIA_HAN_CAI_TRANG:
                    giaHanCaiTrang(player);
                    break;
                case NANG_CAP_DO_THIEN_SU:
                    nangCapDoThienSu(player);
                    break;
                case CHE_TAO_DO_THIEN_SU:
                    openCreateItemAngel(player);
                    break;
                case NANG_CAP_BONG_TAI:
                    nangCapBongTai(player);
                    break;
                case MO_CHI_SO_BONG_TAI:
                    moChiSoBongTai(player);
                    break;

                case CHUYEN_HOA_BANG_VANG:
                    chuyenHoaTrangBiVang(player);
                    break;
                case CHUYEN_HOA_BANG_NGOC:
                    chuyenHoaTrangBiNgoc(player);
                    break;
                // START _ SÁCH TUYỆT KỸ //
                case GIAM_DINH_SACH:
                    giamDinhSach(player);
                    break;
                case TAY_SACH:
                    taySach(player);
                    break;
                case NANG_CAP_SACH_TUYET_KY:
                    nangCapSachTuyetKy(player);
                    break;
                case PHUC_HOI_SACH:
                    phucHoiSach(player);
                    break;
                case PHAN_RA_SACH:
                    phanRaSach(player);
                    break;
                // END _ SÁCH TUYỆT KỸ //
            }
        }
    }

    private boolean replaceItems(Player player, Item reward, int[] quantities, Item... materials) {
        if (reward == null || !reward.isNotNullItem()) return false;
        return exchangeItems(player, reward, quantities, materials);
    }

    private boolean exchangeItems(Player player, Item reward, int[] quantities, Item... materials) {
        List<Item> staged = stageExchange(player, reward, quantities, materials);
        if (staged == null) return false;
        List<Item> bag = player.inventory.itemsBag;
        synchronized (bag) { bag.clear(); bag.addAll(staged); }
        return true;
    }

    private List<Item> stageExchange(Player player, Item reward, int[] quantities, Item... materials) {
        if (quantities.length != materials.length) return null;
        List<Item> bag = player.inventory.itemsBag;
        List<Item> staged = InventoryService.gI().copyList(bag);
        java.util.Set<Item> distinct = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int i = 0; i < materials.length; i++) {
            Item material = materials[i]; int count = quantities[i]; int index = bag.indexOf(material);
            if (index < 0 || !distinct.add(material) || count <= 0 || material.quantity < count) return null;
            Item remaining = staged.get(index); remaining.quantity -= count;
            if (remaining.quantity == 0) staged.set(index, ItemService.gI().createItemNull());
        }
        if (reward != null && !InventoryService.gI().addItemList(staged, ItemService.gI().copyItem(reward), 0)) {
            Service.getInstance().sendThongBao(player, "Hành trang không đủ chỗ nhận vật phẩm"); return null;
        }
        return staged;
    }

    private record CrystalRecipe(Item reward, Item gear, long gold, int gems, int chance,
                                 Item[] materials, int[] quantities) { }

    private int levelTwoCrystalColor(Item item) {
        if (item == null || !item.isNotNullItem() || item.template.type != 30) return -1;
        int id = item.template.behaviorId();
        if (id >= ConstItem.SPL_CAP_2_FIRST && id < ConstItem.SPL_CAP_2_FIRST + 7)
            return id - ConstItem.SPL_CAP_2_FIRST;
        return id == ConstItem.SAO_PHA_LE_964 ? 7 : id == ConstItem.SAO_PHA_LE_965 ? 8 : -1;
    }

    private boolean shinyCrystal(Item item) {
        int id = item.template.behaviorId();
        return item.template.type == 30 && id >= ConstItem.SPL_LAP_LANH_FIRST
                && id < ConstItem.SPL_LAP_LANH_FIRST + 9;
    }

    private boolean canSocketCrystal(Item gear, Item crystal, int stars) {
        if (stars == 9) return counter(gear, CUONG_HOA_SPL_OPTION, 10) == 10
                && option(gear, ConstItem.OPTION_VIEN_O_10) == null
                && option(gear, ConstItem.OPTION_CHI_SO_O_10) == null
                && CrystalStarService.endgameValue(crystal) > 0;
        if (CrystalStarService.endgameKind(crystal) != 0) return false;
        if (stars < 7) {
            int id = crystal.template.behaviorId();
            // Existing black/white crystals retain their legacy use in slots 1-7.
            return !shinyCrystal(crystal) && !(id >= ConstItem.SPL_CAP_2_FIRST && id < ConstItem.SPL_CAP_2_FIRST + 7);
        }
        int id = crystal.template.behaviorId();
        return (stars == 7 || stars == 8) && counter(gear, CUONG_HOA_SPL_OPTION, 10) >= stars + 1
                && (shinyCrystal(crystal) || (id >= 14 && id <= 20));
    }

    private Item crystalMaterial(List<Item> items, int legacyId) {
        return items.stream().filter(item -> item.template.behaviorId() == legacyId).findFirst().orElse(null);
    }

    private Item crystalReward(Item source, int legacyId) {
        Item reward = ItemService.gI().copyItem(source);
        reward.template = ItemService.gI().getLegacyTemplate(legacyId);
        reward.quantity = 1;
        // All newly crafted crystals are bound, including those using bound Hematite.
        if (option(reward, 30) == null) reward.itemOptions.add(new ItemOption(30, 0));
        return reward;
    }

    private CrystalRecipe crystalRecipe(Player player) {
        List<Item> items = player.combineNew.itemsCombine;
        int type = player.combineNew.typeCombine;
        Item hematite = crystalMaterial(items, ConstItem.HEMATITE);
        if (type == NANG_CAP_SAO_PHA_LE) {
            Item source = items.stream().filter(item -> item.template.type == 30
                    && item.template.behaviorId() >= 441 && item.template.behaviorId() <= 447).findFirst().orElse(null);
            Item protection = crystalMaterial(items, 987);
            if (source == null || hematite == null || items.size() != (protection == null ? 2 : 3)) return null;
            ItemOption stat = crystalOption(source);
            if (stat == null || stat.optionTemplate.id != 95 + source.template.behaviorId() - 441) return null;
            Item reward = crystalReward(source, ConstItem.SPL_CAP_2_FIRST + source.template.behaviorId() - 441);
            return new CrystalRecipe(reward, null, 100_000_000L, 50, protection == null ? 30 : 50,
                    protection == null ? new Item[]{source, hematite} : new Item[]{source, hematite, protection},
                    protection == null ? new int[]{1, 1} : new int[]{1, 1, 1});
        }
        if (type == DANH_BONG_SAO_PHA_LE) {
            Item source = items.stream().filter(item -> levelTwoCrystalColor(item) >= 0).findFirst().orElse(null);
            Item stone = crystalMaterial(items, ConstItem.DA_MAI);
            if (source == null || stone == null || items.size() < 2 || items.size() > 3) return null;
            ItemOption stat = crystalOption(source);
            if (stat == null) return null;
            Item normalized = ItemService.gI().copyItem(source);
            normalized.quantity = 1;
            if (option(source, 93) == null) normalized.createTime = 0;
            List<Item> materials = new ArrayList<>();
            List<Integer> quantities = new ArrayList<>();
            int remaining = 2;
            for (Item item : items) {
                if (item == stone) continue;
                Item comparison = ItemService.gI().copyItem(item);
                comparison.quantity = 1;
                if (option(item, 93) == null) comparison.createTime = 0;
                if (!InventoryService.gI().sameItem(normalized, comparison) || remaining == 0) return null;
                int count = Math.min(remaining, item.quantity);
                materials.add(item); quantities.add(count); remaining -= count;
            }
            if (remaining != 0) return null;
            materials.add(stone); quantities.add(1);
            int increase = stat.optionTemplate.id == 97 ? 3 : 1;
            if ((long) stat.param + increase > Integer.MAX_VALUE) return null;
            Item reward = crystalReward(source, ConstItem.SPL_LAP_LANH_FIRST + levelTwoCrystalColor(source));
            crystalOption(reward).param += increase;
            return new CrystalRecipe(reward, null, 100_000_000L, 0, 30,
                    materials.toArray(new Item[0]), quantities.stream().mapToInt(Integer::intValue).toArray());
        }
        if (type == CUONG_HOA_LO_SAO_PHA_LE) {
            Item gear = items.stream().filter(this::isTrangBiPhaLeHoa).findFirst().orElse(null);
            Item chisel = crystalMaterial(items, ConstItem.DUI_DUC);
            int strengthenedTo = gear == null ? -1 : counter(gear, CUONG_HOA_SPL_OPTION, 10);
            int next = strengthenedTo == 0 ? 8 : strengthenedTo + 1;
            if (items.size() != 3 || gear == null || hematite == null || chisel == null || gear.quantity != 1
                    || next < 8 || next > 10 || counter(gear, 107, MAX_STAR_ITEM) < next
                    || counter(gear, 102, MAX_STAR_ITEM) < 0 || (strengthenedTo != 0 && strengthenedTo < 8)) return null;
            Item reward = ItemService.gI().copyItem(gear);
            // This fork already uses official option 228 for an unrelated tooltip.
            ItemOption strengthened = option(reward, CUONG_HOA_SPL_OPTION);
            if (strengthened == null) reward.itemOptions.add(new ItemOption(CUONG_HOA_SPL_OPTION, next));
            else strengthened.param = next;
            return new CrystalRecipe(reward, gear, 0, next == 10 ? 100 : 50, 50,
                    new Item[]{gear, hematite, chisel}, new int[]{1, 1, 1});
        }
        if (type == TAO_DA_HEMATILE) {
            int remaining = 5;
            List<Item> used = new ArrayList<>();
            List<Integer> counts = new ArrayList<>();
            for (Item item : items) {
                if (levelTwoCrystalColor(item) < 0) return null;
                int count = Math.min(remaining, item.quantity);
                if (count > 0) { used.add(item); counts.add(count); remaining -= count; }
            }
            if (remaining != 0) return null;
            Item reward = ItemService.gI().createLegacyItem((short) ConstItem.HEMATITE);
            // Material conversion cannot turn bound crystals into tradable Hematite.
            reward.itemOptions.add(new ItemOption(30, 0));
            return new CrystalRecipe(reward, null, 1_000_000L, 0, 100,
                    used.toArray(new Item[0]), counts.stream().mapToInt(Integer::intValue).toArray());
        }
        return null;
    }

    private void showCrystalRecipe(Player player) {
        CrystalRecipe recipe = crystalRecipe(player);
        if (recipe == null) {
            baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Nguyên liệu chưa đủ hoặc không phù hợp.\n" + getTextInfoTabCombine(player.combineNew.typeCombine), "Đóng");
            return;
        }
        player.combineNew.goldCombine = Math.toIntExact(recipe.gold);
        player.combineNew.gemCombine = recipe.gems;
        player.combineNew.ratioCombine = recipe.chance;
        StringBuilder text = new StringBuilder("|2|Nhận: ").append(recipe.reward.template.name)
                .append('\n');
        if (recipe.reward.template.type == 30) text.append(crystalOption(recipe.reward).getOptionString()).append('\n');
        text.append("Tỉ lệ thành công: ").append(recipe.chance).append("%\n|0|");
        for (int i = 0; i < recipe.materials.length; i++)
            if (recipe.materials[i] != recipe.gear) text.append("Cần ").append(recipe.quantities[i])
                    .append(' ').append(recipe.materials[i].template.name).append('\n');
        text.append("Phí: ").append(Util.numberToMoney(recipe.gold)).append(" vàng, ")
                .append(recipe.gems).append(" ngọc (xanh hoặc hồng)");
        if (recipe.gear != null) {
            int next = option(recipe.reward, CUONG_HOA_SPL_OPTION).param;
            text.append("\nThành công mở quyền khảm ô ").append(next).append(", chưa cộng chỉ số.\n")
                    .append(next == 10 ? "Khảm Ngọc Rồng Xanh hoặc SPL Ánh Kim vào ô 10."
                            : "Khảm SPL lấp lánh hoặc Ngọc Rồng thường vào ô này.");
        }
        if (recipe.chance < 100) text.append("\n|7|Thất bại mất đủ nguyên liệu và phí")
                .append(recipe.gear == null ? "" : ", giữ nguyên trang bị");
        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, text.toString(), "Thực hiện", "Từ chối");
    }

    private void combineCrystal(Player player) {
        CrystalRecipe recipe = crystalRecipe(player);
        if (recipe == null) return;
        if (player.inventory.gold < recipe.gold || player.inventory.gem < 0 || player.inventory.ruby < 0
                || (long) player.inventory.gem + player.inventory.ruby < recipe.gems) {
            Service.getInstance().sendThongBao(player, "Bạn không đủ vàng hoặc ngọc"); return;
        }
        // Check the successful output fits before charging or drawing randomness.
        List<Item> staged = stageExchange(player, recipe.reward, recipe.quantities, recipe.materials);
        if (staged == null) return;
        boolean success = recipe.chance == 100 || roll(recipe.chance, 100);
        if (success) {
            List<Item> bag = player.inventory.itemsBag;
            synchronized (bag) { bag.clear(); bag.addAll(staged); }
        } else {
            int from = recipe.gear == null ? 0 : 1;
            if (!exchangeItems(player, null, java.util.Arrays.copyOfRange(recipe.quantities, from, recipe.quantities.length),
                    java.util.Arrays.copyOfRange(recipe.materials, from, recipe.materials.length))) return;
        }
        player.inventory.subGold(recipe.gold);
        int ruby = Math.min(player.inventory.ruby, recipe.gems);
        player.inventory.subRuby(ruby); player.inventory.subGem(recipe.gems - ruby);
        if (success) sendEffectSuccessCombine(player); else sendEffectFailCombine(player);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void nangCapThanLinhLenHuyDiet(Player player) {
        List<Item> items = player.combineNew.itemsCombine;
        if (items.size() != 3 || items.stream().anyMatch(i -> !i.isDTL() || i.quantity != 1)
                || player.inventory.gold < COST_NANG_CAP_DO_TL) return;
        Item first = items.get(0);
        int gender = first.template.type == 4 ? player.gender : first.template.gender;
        if (gender < 0 || gender > 2 || first.template.type < 0 || first.template.type > 4) return;
        Item reward = ItemService.gI().createDestroyClothes(gender, first.template.type);
        if (!replaceItems(player, reward, new int[]{1,1,1}, items.toArray(new Item[0]))) return;
        player.inventory.subGold(COST_NANG_CAP_DO_TL); sendEffectSuccessCombine(player);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void nangCapBongTai(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            int gold = GOLD_BONG_TAI2;
            if (player.inventory.gold < gold) {
                Service.getInstance().sendThongBao(player, "Không đủ vàng để thực hiện");
                return;
            }
            int gem = GEM_BONG_TAI2;
            if (player.inventory.gem < gem) {
                Service.getInstance().sendThongBao(player, "Không đủ ngọc để thực hiện");
                return;
            }
            Item bongtai = null;
            Item manhvobt = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (checkBongTaiNangCap(item)) {
                    bongtai = item;
                } else if (item.template.behaviorId() == 933) {
                    manhvobt = item;
                }
            }
            if (bongtai != null && manhvobt != null) {
                int level = 0;
                for (ItemOption io : bongtai.itemOptions) {
                    if (io.optionTemplate.id == 72) {
                        level = io.param;
                        break;
                    }
                }
                if (level < 2) {
                    int lvbt = lvbt(bongtai);
                    int soluongMVBT = 0;

                    for (ItemOption io : manhvobt.itemOptions) {
                        if (io.optionTemplate.id == 31) {
                            soluongMVBT = io.param;
                            break;
                        }
                    }
                    int countmvbt = getcountmvbtnangbt(lvbt);
                    if (countmvbt > soluongMVBT) {
                        Service.getInstance().sendThongBao(player, "Không đủ Mảnh vỡ bông tai");
                        return;
                    }
                    player.inventory.gold -= gold;
                    player.inventory.gem -= gem;
                    if (roll(50, 100)) {
                        bongtai.template = ItemService.gI().getLegacyTemplate(getidbtsaukhilencap(lvbt));
                        clearEarringStats(bongtai);
                        bongtai.itemOptions.add(new ItemOption(72, lvbt + 1));
                        sendEffectSuccessCombine(player);
                        InventoryService.gI().subQuantityItemsBag(player, manhvobt, countmvbt);
                    } else {
                        sendEffectFailCombine(player);
                        InventoryService.gI().subQuantityItemsBag(player, manhvobt, 99);
                    }
                    InventoryService.gI().sendItemBags(player);
                    Service.getInstance().sendMoney(player);
                    reOpenItemCombine(player);
                }
            }
        }
    }

    // START _ SÁCH TUYỆT KỸ
    private void giamDinhSach(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {

            Item sachTuyetKy = null;
            Item buaGiamDinh = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (issachTuyetKy(item)) {
                    sachTuyetKy = item;
                } else if (item.template.behaviorId() == 1283) {
                    buaGiamDinh = item;
                }
            }
            if (sachTuyetKy != null && buaGiamDinh != null) {
                ItemOption marker = option(sachTuyetKy, 229);
                if (marker != null && marker.param == 0
                        && sachTuyetKy.itemOptions.stream().filter(io -> io.optionTemplate.id == 229).count() == 1
                        && sachTuyetKy.itemOptions.stream().noneMatch(io -> io.optionTemplate.id == 50
                                || io.optionTemplate.id == 77 || io.optionTemplate.id == 103)) {
                    Item sachTuyetKy_2 = ItemService.gI().copyItem(sachTuyetKy);
                    sachTuyetKy_2.quantity = 1;
                    int markerIndex = sachTuyetKy.itemOptions.indexOf(marker);
                    int tyle = new Random().nextInt(100);
                    if (tyle >= 0 && tyle <= 33) {
                        sachTuyetKy_2.itemOptions.set(markerIndex, new ItemOption(50, new Random().nextInt(5, 10)));
                    } else if (tyle > 33 && tyle <= 66) {
                        sachTuyetKy_2.itemOptions.set(markerIndex, new ItemOption(77, new Random().nextInt(10, 15)));
                    } else {
                        sachTuyetKy_2.itemOptions.set(markerIndex, new ItemOption(103, new Random().nextInt(10, 15)));
                    }
                    if (!replaceItems(player, sachTuyetKy_2, new int[]{1,1}, sachTuyetKy, buaGiamDinh)) return;
                    sendEffectSuccessCombine(player);
                    InventoryService.gI().sendItemBags(player);
                    reOpenItemCombine(player);
                } else {
                    Service.getInstance().sendThongBao(player, "Còn cái nịt mà giám");
                    return;
                }
            }
        }
    }

    private void nangCapSachTuyetKy(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {

            Item sachTuyetKy = null;
            Item kimBamGiay = null;

            for (Item item : player.combineNew.itemsCombine) {
                if (issachTuyetKy(item) && (item.template.behaviorId() == 1285 || item.template.behaviorId() == 1287 || item.template.behaviorId() == 1289)) {
                    sachTuyetKy = item;
                } else if (item.template.behaviorId() == 1282) {
                    kimBamGiay = item;
                }
            }
            if (sachTuyetKy != null && kimBamGiay != null) {
                Item sachTuyetKy_2 = ItemService.gI().createLegacyItem((short) (sachTuyetKy.template.behaviorId() + 1));
                sachTuyetKy_2.createTime = sachTuyetKy.createTime;
                if (kimBamGiay.quantity < 10) {
                    Service.getInstance().sendThongBao(player, "Không đủ Kìm bấm giấy mà đòi nâng cấp");
                    return;
                }
                if (bookStat(sachTuyetKy) == null) {
                    Service.getInstance().sendThongBao(player, "Chưa giám định mà đòi nâng cấp");
                    return;
                }
                if (!roll(10, 100)) {
                    InventoryService.gI().subQuantityItemsBag(player, kimBamGiay, 10);
                    sendEffectFailCombine(player); InventoryService.gI().sendItemBags(player); reOpenItemCombine(player); return;
                }
                for (int i = 0; i < sachTuyetKy.itemOptions.size(); i++) {
                    sachTuyetKy_2.itemOptions.add(new ItemOption(sachTuyetKy.itemOptions.get(i)));
                }
                if (!replaceItems(player, sachTuyetKy_2, new int[]{1,10}, sachTuyetKy, kimBamGiay)) return;
                sendEffectSuccessCombine(player);
                InventoryService.gI().sendItemBags(player);
                reOpenItemCombine(player);

            }
        }
    }

    private void phucHoiSach(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            Item cuonSachCu = InventoryService.gI().findItemBagByTemp(player, (short) 1284);
            int goldPhanra = 10_000_000;
            Item sachTuyetKy = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (issachTuyetKy(item)) {
                    sachTuyetKy = item;
                }
            }
            if (sachTuyetKy != null) {
                int doBen = 0;
                ItemOption optionLevel = null;
                for (ItemOption io : sachTuyetKy.itemOptions) {
                    if (io.optionTemplate.id == 231) {
                        doBen = io.param;
                        optionLevel = io;
                        break;
                    }
                }
                if (cuonSachCu == null) {
                    Service.getInstance().sendThongBaoOK(player, "Cần sách tuyệt kỹ và 10 cuốn sách cũ");
                    return;
                }
                if (cuonSachCu.quantity < 10) {
                    Service.getInstance().sendThongBaoOK(player, "Cần sách tuyệt kỹ và 10 cuốn sách cũ");
                    return;
                }
                if (player.inventory.gold < goldPhanra) {
                    Service.getInstance().sendThongBao(player, "Không có tiền mà đòi phục hồi à");
                    return;
                }
                if (optionLevel != null && doBen >= 0 && doBen < 1000) {
                    for (int i = 0; i < sachTuyetKy.itemOptions.size(); i++) {
                        if (sachTuyetKy.itemOptions.get(i).optionTemplate.id == 231) {
                            sachTuyetKy.itemOptions.get(i).param = 1000;
                            break;
                        }
                    }
                    player.inventory.gold -= 10_000_000;
                    InventoryService.gI().subQuantityItemsBag(player, cuonSachCu, 10);
                    InventoryService.gI().sendItemBags(player);
                    Service.getInstance().sendMoney(player);
                    sendEffectSuccessCombine(player);
                    reOpenItemCombine(player);
                } else {
                    Service.getInstance().sendThongBao(player, "Còn dùng được phục hồi ăn cứt à");
                    return;
                }
            }
        }
    }

    private void phanRaSach(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            Item cuonSachCu = ItemService.gI().createLegacyItem((short) 1284, 5);
            int goldPhanra = 10_000_000;
            Item sachTuyetKy = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (issachTuyetKy(item)) {
                    sachTuyetKy = item;
                }
            }
            if (sachTuyetKy != null) {
                int luotTay = 0;
                ItemOption optionLevel = null;
                for (ItemOption io : sachTuyetKy.itemOptions) {
                    if (io.optionTemplate.id == 230) {
                        luotTay = io.param;
                        optionLevel = io;
                        break;
                    }
                }
                if (player.inventory.gold < goldPhanra) {
                    Service.getInstance().sendThongBao(player, "Không có tiền mà đòi phân rã à");
                    return;
                }
                if (luotTay == 0) {

                    if (!replaceItems(player, cuonSachCu, new int[]{1}, sachTuyetKy)) return;
                    player.inventory.gold -= goldPhanra;
                    InventoryService.gI().sendItemBags(player);
                    Service.getInstance().sendMoney(player);
                    sendEffectSuccessCombine(player);
                    reOpenItemCombine(player);

                } else {
                    Service.getInstance().sendThongBao(player, "Còn dùng được phân rã ăn cứt à");
                    return;
                }
            }
        }
    }

    private void taySach(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            Item sachTuyetKy = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (issachTuyetKy(item)) {
                    sachTuyetKy = item;
                }
            }
            if (sachTuyetKy != null) {
                int luotTay = 0;
                ItemOption optionLevel = null;
                for (ItemOption io : sachTuyetKy.itemOptions) {
                    if (io.optionTemplate.id == 230) {
                        luotTay = io.param;
                        optionLevel = io;
                        break;
                    }
                }
                if (luotTay <= 0 || counter(sachTuyetKy, 230, Integer.MAX_VALUE) < 0) {
                    Service.getInstance().sendThongBao(player, "Còn cái nịt mà tẩy");
                    return;
                }
                ItemOption stat = bookStat(sachTuyetKy);
                if (stat == null) {
                    Service.getInstance().sendThongBao(player, "Còn cái nịt mà tẩy");
                    return;
                }
                Item sachTuyetKy_2 = ItemService.gI().copyItem(sachTuyetKy);
                sachTuyetKy_2.quantity = 1;
                sachTuyetKy_2.itemOptions.set(sachTuyetKy.itemOptions.indexOf(stat), new ItemOption(229, 0));
                option(sachTuyetKy_2, 230).param--;
                if (!replaceItems(player, sachTuyetKy_2, new int[]{1}, sachTuyetKy)) return;
                sendEffectSuccessCombine(player);
                InventoryService.gI().sendItemBags(player);
                reOpenItemCombine(player);
            }
        }
    }

    // END _ SÁCH TUYỆT KỸ
    private ItemOption bookStat(Item book) {
        if (option(book, 229) != null) return null;
        List<ItemOption> stats = book.itemOptions.stream().filter(io -> io.optionTemplate.id == 50
                || io.optionTemplate.id == 77 || io.optionTemplate.id == 103).toList();
        return stats.size() == 1 && stats.get(0).param > 0 ? stats.get(0) : null;
    }

    private short getidbtsaukhilencap(int lvbtcu) {
        switch (lvbtcu) {
            case 1:
                return 921;
            case 2:
                return 1128;
        }
        return 0;
    }

    private void clearEarringStats(Item item) {
        item.itemOptions.removeIf(option -> switch (option.optionTemplate.id) {
            case 30, 93, 196, 199, 86, 87 -> false;
            default -> true;
        });
    }

    private void moChiSoBongTai(Player player) {
        if (player.combineNew.itemsCombine.size() == 3) {
            int gold = player.combineNew.goldCombine;
            int gem = Gem_MOCS_BONG_TAI;
            if (player.inventory.gem < gem) {
                Service.getInstance().sendThongBao(player, "Không đủ ngọc để thực hiện");
                return;
            }
            Item bongTai = null;
            Item manhHon = null;
            Item daXanhLam = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (item.template.behaviorId() == 921) {
                    bongTai = item;
                } else if (item.template.behaviorId() == 934) {
                    manhHon = item;
                } else if (item.template.behaviorId() == 935) {
                    daXanhLam = item;
                }
            }
            if (bongTai != null && daXanhLam != null && manhHon != null && manhHon.quantity >= 99) {
                player.inventory.gem -= gem;
                InventoryService.gI().subQuantityItemsBag(player, manhHon, 99);
                InventoryService.gI().subQuantityItemsBag(player, daXanhLam, 1);
                if (roll(RATIO_NANG_CAP, 100)) {

                    clearEarringStats(bongTai);

                    int rdUp = Util.nextInt(0, 7);
                    switch (rdUp) {
                        case 0:
                            bongTai.itemOptions.add(new ItemOption(50, Util.nextInt(5, 25)));
                            break;
                        case 1:
                            bongTai.itemOptions.add(new ItemOption(77, Util.nextInt(5, 25)));
                            break;
                        case 2:
                            bongTai.itemOptions.add(new ItemOption(103, Util.nextInt(5, 25)));
                            break;
                        case 3:
                            bongTai.itemOptions.add(new ItemOption(108, Util.nextInt(5, 25)));
                            break;
                        case 4:
                            bongTai.itemOptions.add(new ItemOption(94, Util.nextInt(5, 15)));
                            break;
                        case 5:
                            bongTai.itemOptions.add(new ItemOption(14, Util.nextInt(5, 15)));
                            break;
                        case 6:
                            bongTai.itemOptions.add(new ItemOption(80, Util.nextInt(5, 25)));
                            break;
                        case 7:
                            bongTai.itemOptions.add(new ItemOption(81, Util.nextInt(5, 25)));
                            break;
                    }
                    bongTai.itemOptions.add(new ItemOption(38, 0));
                    bongTai.itemOptions.add(new ItemOption(72, 2));
                    sendEffectSuccessCombine(player);
                } else {
                    sendEffectFailCombine(player);
                }
                InventoryService.gI().sendItemBags(player);
                Service.getInstance().sendMoney(player);
                reOpenItemCombine(player);
            }
        }
    }

    private void openCreateItemAngel(Player player) {
        List<Item> items = player.combineNew.itemsCombine;
        if (items.size() != 3 || player.inventory.gold < COST) return;
        Item recipe = items.stream().filter(i -> i.isCongThuc() && i.quantity >= 99).findFirst().orElse(null);
        Item stone = items.stream().filter(i -> i.template.behaviorId() == 1311 && i.quantity >= 99).findFirst().orElse(null);
        Item fragments = items.stream().filter(i -> i.isManhTS() && i.quantity >= 999).findFirst().orElse(null);
        if (recipe == null || stone == null || fragments == null) return;
        int gender = recipe.template.gender > 2 ? player.gender : recipe.template.gender;
        if (gender < 0 || gender > 2) return;
        short[][] ids = {{1048,1051,1054,1057,1060}, {1049,1052,1055,1058,1061}, {1050,1053,1056,1059,1062}};
        Item reward = ItemService.gI().DoThienSu(ids[gender][fragments.typeIdManh()], gender);
        if (!replaceItems(player, reward, new int[]{99,99,999}, recipe, stone, fragments)) return;
        player.inventory.subGold(COST); sendEffectSuccessCombine(player);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void nangCapDoThienSu(Player player) {
        if (player.combineNew.itemsCombine.size() > 1) {
            int ratioLuckyStone = 0, ratioRecipe = 0, ratioUpgradeStone = 0;
            List<Item> list = new ArrayList<>();
            Item angelClothes = null;
            Item craftingRecipe = null;
            for (Item item : player.combineNew.itemsCombine) {
                int id = item.template.behaviorId();
                if (item.isNotNullItem()) {
                    if (isAngelClothes(id)) {
                        angelClothes = item;
                    } else if (isLuckyStone(id)) {
                        ratioLuckyStone += getRatioLuckyStone(id);
                        list.add(item);
                    } else if (isUpgradeStone(id)) {
                        ratioUpgradeStone += getRatioUpgradeStone(id);
                        list.add(item);
                    } else if (isCraftingRecipe(id)) {
                        ratioRecipe += getRatioCraftingRecipe(id);
                        craftingRecipe = item;
                        list.add(item);
                    }
                }
            }
            if (angelClothes == null || craftingRecipe == null || angelClothes.template.gender != craftingRecipe.template.gender) return;
            boolean canUpgrade = true;
            for (ItemOption io : angelClothes.itemOptions) {
                int optId = io.optionTemplate.id;
                if (optId == 41) {
                    canUpgrade = false;
                }
            }
            if (canUpgrade) {
                if (angelClothes != null && craftingRecipe != null) {
                    int ratioTotal = (20 + ratioUpgradeStone + ratioRecipe);
                    int ratio = ratioTotal > 75 ? ratio = 75 : ratioTotal;
                    if (player.inventory.gold >= COST_DAP_DO_KICH_HOAT) {
                        if (roll(ratio, 150)) {
                            int num = 0;
                            if (roll(ratioLuckyStone, 150)) {
                                num = 15;
                            } else if (Util.isTrue(5, 100)) {
                                num = Util.nextInt(10, 15);
                            } else if (Util.isTrue(20, 100)) {
                                num = Util.nextInt(1, 10);
                            }
                            RandomCollection<Integer> rd = new RandomCollection<>();
                            rd.add(50, 1);
                            rd.add(25, 2);
                            rd.add(10, 3);
                            rd.add(5, 4);
                            int color = rd.next();
                            for (ItemOption io : angelClothes.itemOptions) {
                                int optId = io.optionTemplate.id;
                                switch (optId) {
                                    case 47: // giáp
                                    case 6: // hp
                                    case 26: // hp/30s
                                    case 22: // hp k
                                    case 0: // sức đánh
                                    case 7: // ki
                                    case 28: // ki/30s
                                    case 23: // ki k
                                    case 14: // crit
                                        io.param = (int)Math.min(Integer.MAX_VALUE, (long)io.param * (100 + num) / 100);
                                        break;
                                }
                            }
                            angelClothes.itemOptions.add(new ItemOption(41, color));
                            for (int i = 0; i < color; i++) {
                                angelClothes.itemOptions
                                        .add(new ItemOption(Util.nextInt(201, 212), Util.nextInt(1, 10)));
                            }
                            sendEffectSuccessCombine(player);
                            Service.getInstance().sendThongBao(player, "Chúc mừng bạn đã nâng cấp thành công");
                        } else {
                            sendEffectFailCombine(player);
                            Service.getInstance().sendThongBao(player, "Chúc bạn đen nốt lần sau");
                        }
                        for (Item it : list) {
                            InventoryService.gI().subQuantityItemsBag(player, it, 1);
                        }
                        player.inventory.subGold(COST_DAP_DO_KICH_HOAT);
                        InventoryService.gI().sendItemBags(player);
                        Service.getInstance().sendMoney(player);
                        reOpenItemCombine(player);
                    }
                }
            }
        }
    }

    private void chuyenHoaTrangBiVang(Player player) { chuyenHoaTrangBi(player, false); }
    private void chuyenHoaTrangBiNgoc(Player player) { chuyenHoaTrangBi(player, true); }

    private Item transferResult(Player player, boolean gems) {
        if (player.combineNew.itemsCombine.size() != 2) return null;
        Item source = player.combineNew.itemsCombine.get(0), target = player.combineNew.itemsCombine.get(1);
        int level = counter(source, 72, MAX_LEVEL_ITEM);
        if (source == target || source.quantity != 1 || target.quantity != 1 || !isTrangBiGoc(source)
                || !isTrangBiChuyenHoa(target) || !isCheckTrungTypevsGender(source, target) || level < 4
                || counter(target, 72, MAX_LEVEL_ITEM) != 0 || counter(target, 102, MAX_STAR_ITEM) != 0
                || counter(target, 107, MAX_STAR_ITEM) != 0 || counter(source, 102, MAX_STAR_ITEM) < 0
                || counter(source, 107, MAX_STAR_ITEM) < 0) return null;
        Item result = ItemService.gI().copyItem(target);
        // Transferring options must not restart or extend either item's lifetime.
        for (int id : new int[]{93, 196}) {
            if (counter(source, id, Integer.MAX_VALUE) < 0 || counter(target, id, Integer.MAX_VALUE) < 0) return null;
            ItemOption sourceExpiry = option(source, id), targetExpiry = option(target, id);
            if (sourceExpiry == null) continue;
            boolean useSource = targetExpiry == null || (id == 93
                    ? source.createTime + sourceExpiry.param * 86400000L < target.createTime + targetExpiry.param * 86400000L
                    : sourceExpiry.param < targetExpiry.param);
            if (useSource) {
                result.itemOptions.removeIf(existing -> existing.optionTemplate.id == id);
                result.itemOptions.add(new ItemOption(sourceExpiry));
                if (id == 93) result.createTime = source.createTime;
            }
        }
        ItemOption stat = upgradeStat(result);
        if (stat == null || stat.param < 0) return null;
        int targetLevel = gems ? level - 1 : level;
        int drops = counter(source, 232, Integer.MAX_VALUE);
        if (drops < 0) return null;
        long value = (long)stat.param * (100 + targetLevel * 10) / 100;
        value -= value * Math.min(100L, (long)drops * 10) / 100;
        stat.param = (int)Math.min(Integer.MAX_VALUE, Math.max(0L, value));
        for (ItemOption option : source.itemOptions) {
            int id = option.optionTemplate.id;
            if (id == 72 || id == 73 || id == 93 || id == 196 || id == 0 || id == 47 || id == 6 || id == 7 || id == 14 || id == 22 || id == 23) continue;
            result.itemOptions.removeIf(existing -> existing.optionTemplate.id == id);
            result.itemOptions.add(new ItemOption(option));
        }
        int socketCritical = counter(source, ConstItem.OPTION_CHI_MANG_KHAM, Integer.MAX_VALUE);
        if (socketCritical < 0 || counter(source, 14, Integer.MAX_VALUE) < socketCritical) return null;
        if (socketCritical > 0) {
            ItemOption critical = option(result, 14);
            if (critical == null) result.itemOptions.add(new ItemOption(14, socketCritical));
            else {
                if ((long)critical.param + socketCritical > Integer.MAX_VALUE) return null;
                critical.param += socketCritical;
            }
        }
        result.itemOptions.removeIf(option -> option.optionTemplate.id == 72);
        result.itemOptions.add(new ItemOption(72, targetLevel));
        return result;
    }

    private void chuyenHoaTrangBi(Player player, boolean gems) {
        if (gems ? player.inventory.gem < 5000 : player.inventory.gold < 2000000000L) return;
        Item reward = transferResult(player, gems);
        if (reward == null || !replaceItems(player, reward, new int[]{1,1},
                player.combineNew.itemsCombine.get(0), player.combineNew.itemsCombine.get(1))) return;
        if (gems) player.inventory.subGem(5000); else player.inventory.subGold(2000000000L);
        sendEffectSuccessCombine(player);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void giaHanCaiTrang(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            Item caitrang = null, vegiahan = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (item.isNotNullItem()) {
                    if (item.template.type == 5) {
                        caitrang = item;
                    } else if (item.template.behaviorId() == 2022) {
                        vegiahan = item;
                    }
                }
            }
            if (caitrang != null && vegiahan != null) {
                if (player.inventory.gold >= COST_GIA_HAN_CAI_TRANG) {
                    ItemOption expiredDate = null;
                    boolean canBeExtend = true;
                    for (ItemOption io : caitrang.itemOptions) {
                        if (io.optionTemplate.id == 93) {
                            expiredDate = io;
                        }
                        if (io.optionTemplate.id == 199) {
                            canBeExtend = false;
                        }
                    }
                    if (canBeExtend) {
                        if (expiredDate != null && expiredDate.param > 0 && expiredDate.param < Integer.MAX_VALUE) {
                            player.inventory.subGold(COST_GIA_HAN_CAI_TRANG);
                            sendEffectSuccessCombine(player);
                            expiredDate.param++;
                            InventoryService.gI().subQuantityItemsBag(player, vegiahan, 1);
                            InventoryService.gI().sendItemBags(player);
                            Service.getInstance().sendMoney(player);
                            reOpenItemCombine(player);
                        }
                    }
                }
            }
        }
    }

    private void dapDoKichHoatCaoCap(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            List<Item> items = player.combineNew.itemsCombine;
            if (items.stream().allMatch(it -> isDestroyClothes(it.template.id) && it.quantity == 1)) {
                if (player.inventory.gold >= COST_DAP_DO_KICH_HOAT) {


                    int soluongitem = ConstItem.LIST_ITEM_CLOTHES[0][0].length;
                    int id;

                    if (Util.isTrue(98, 100)) {
                        if (Util.isTrue(60, 100)) {
                            id = (Util.nextInt(0, soluongitem - 7));
                        } else {
                            id = (Util.nextInt(5, soluongitem - 2));
                        }
                    } else {
                        id = soluongitem - 1;
                    }

                    sendEffectSuccessCombine(player);

                    Item firstItem = items.get(0);
                    int gender = firstItem.template.gender;
                    if (gender == 3)
                        gender = player.gender;

                    Item item = ItemService.gI().createLegacyItem(
                            (short) ConstItem.LIST_ITEM_CLOTHES[gender][firstItem.template.type][id]);

                    RewardService.gI().initBaseOptionClothes(item.template.id, item.template.type, item.itemOptions);
                    RewardService.gI().initActivationOption(gender, item.template.type, item.itemOptions);

                    if (!replaceItems(player, item, new int[]{1,1}, items.toArray(new Item[0]))) return;
                    player.inventory.subGold(COST_DAP_DO_KICH_HOAT);

                    InventoryService.gI().sendItemBags(player);
                    Service.getInstance().sendMoney(player);
                    reOpenItemCombine(player);
                } else {
                    Service.getInstance().sendThongBao(player, "Hành trang đã đầy hoặc không đủ vàng");
                }
            } else {
                Service.getInstance().sendThongBao(player, "Cần đúng 2 món huỷ diệt");
            }
        }
    }

    private void doiManhKichHoat(Player player) {
        if (player.combineNew.itemsCombine.size() == 2 || player.combineNew.itemsCombine.size() == 3) {
            Item nr1s = null, doThan = null, buaBaoVe = null;
            for (Item it : player.combineNew.itemsCombine) {
                if (it.template.behaviorId() == 14) {
                    nr1s = it;
                } else if (it.template.behaviorId() == 2010) {
                    buaBaoVe = it;
                } else if (it.template.behaviorId() >= 555 && it.template.behaviorId() <= 567) {
                    doThan = it;
                }
            }
            if (nr1s != null && doThan != null) {
                if (InventoryService.gI().getCountEmptyBag(player) > 0
                        && player.inventory.gold >= COST_DOI_MANH_KICH_HOAT) {
                    player.inventory.gold -= COST_DOI_MANH_KICH_HOAT;
                    int tiLe = buaBaoVe != null ? 100 : 50;
                    if (Util.isTrue(tiLe, 100)) {
                        sendEffectSuccessCombine(player);
                        Item item = ItemService.gI().createLegacyItem((short) 2009);
                        item.itemOptions.add(new ItemOption(30, 0));
                        InventoryService.gI().addItemBag(player, item, 0);
                    } else {
                        sendEffectFailCombine(player);
                    }
                    InventoryService.gI().subQuantityItemsBag(player, nr1s, 1);
                    InventoryService.gI().subQuantityItemsBag(player, doThan, 1);
                    if (buaBaoVe != null) {
                        InventoryService.gI().subQuantityItemsBag(player, buaBaoVe, 1);
                    }
                    InventoryService.gI().sendItemBags(player);
                    Service.getInstance().sendMoney(player);
                    reOpenItemCombine(player);
                }
            } else {
                this.baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Hãy chọn 1 trang bị thần linh và 1 viên ngọc rồng 1 sao", "Đóng");
            }
        }
    }

    private void doihopquahalloween(Player player) {
        if (player.combineNew.itemsCombine.size() == 5) {
            Item bikiep = player.combineNew.itemsCombine.stream()
                    .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 590).findFirst().orElse(null);
            Item vpsk1 = player.combineNew.itemsCombine.stream()
                    .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 2138).findFirst().orElse(null);
            Item vpsk2 = player.combineNew.itemsCombine.stream()
                    .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 900).findFirst().orElse(null);
            Item vpsk3 = player.combineNew.itemsCombine.stream()
                    .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 903).findFirst().orElse(null);
            Item vpsk4 = player.combineNew.itemsCombine.stream()
                    .filter(item -> item.isNotNullItem() && item.template.behaviorId() == 899).findFirst().orElse(null);
            // Item dhd = player.combineNew.itemsCombine.stream().filter(item ->
            // item.isNotNullItem() && item.template.id >= 650 && item.template.id <=
            // 662).findFirst().orElse(null);

            if (bikiep == null || bikiep.quantity < 999) {
                Service.gI().sendThongBao(player, "Ngươi còn thiếu bí kiếp");
                return;
            }

            if (vpsk1 == null || vpsk1.quantity < 99) {
                Service.gI().sendThongBao(player, "Ngươi còn thiếu bí ngô");
                return;
            }

            if (vpsk2 == null || vpsk2.quantity < 99) {
                Service.gI().sendThongBao(player, "Ngươi còn thiếu súp bí hắc ám");
                return;
            }

            if (vpsk3 == null || vpsk3.quantity < 10) {
                Service.gI().sendThongBao(player, "Ngươi còn thiếu Hamburger sâu");
                return;
            }
            if (vpsk4 == null || vpsk4.quantity < 30) {
                Service.gI().sendThongBao(player, "Ngươi còn thiếu kẹo 1 mắt");
                return;
            }
            // if (dhd == null || dhd.quantity < 1) {
            // Service.gI().sendThongBao(player, "Ngươi còn thiếu một món đồ hủy diệt");
            // return;
            // }

            Item reward = ItemService.gI().createLegacyItem((short)2139);
            reward.itemOptions.add(new ItemOption(30, 1));
            if (!replaceItems(player, reward, new int[]{999,99,99,10,30}, bikiep, vpsk1, vpsk2, vpsk3, vpsk4)) return;
            sendEffectSuccessCombine(player);

            InventoryService.gI().sendItemBags(player);

            reOpenItemCombine(player);

        } else {
            Service.gI().sendThongBao(player, "Thiếu vật phảm");
        }
    }

    private void dapDoKichHoat(Player player) {
        List<Item> items = player.combineNew.itemsCombine;
        if (items.size() < 1 || items.size() > 2 || player.inventory.gold < COST_DAP_DO_KICH_HOAT) return;
        Item dhd = items.stream().filter(this::isHuyDiet).findFirst().orElse(null);
        Item dtl = items.stream().filter(Item::isDTL).findFirst().orElse(null);
        if (dhd == null || dhd.quantity != 1 || (items.size() == 2 && (dtl == null || dtl.quantity != 1))) return;
        Item[] materials = dtl == null ? new Item[]{dhd} : new Item[]{dhd, dtl};
        int[] quantities = dtl == null ? new int[]{1} : new int[]{1, 1};
        int gender = dhd.template.gender < 3 ? dhd.template.gender : player.gender;
        if (gender < 0 || gender > 2 || dhd.template.type < 0 || dhd.template.type > 4) return;
        Item reward = ItemService.gI().createLegacyItem((short)getTempIdItemC0(gender, dhd.template.type));
        RewardService.gI().initBaseOptionClothes(reward.template.id, reward.template.type, reward.itemOptions);
        RewardService.gI().initActivationOption(gender, reward.template.type, reward.itemOptions);
        List<Item> staged = stageExchange(player, reward, quantities, materials);
        if (staged == null) return;
        boolean success = roll(dtl == null ? 40 : 100, 100);
        if (success) {
            synchronized (player.inventory.itemsBag) {
                player.inventory.itemsBag.clear(); player.inventory.itemsBag.addAll(staged);
            }
        } else if (!exchangeItems(player, null, quantities, materials)) return;
        player.inventory.gold -= COST_DAP_DO_KICH_HOAT;
        if (success) sendEffectSuccessCombine(player); else sendEffectFailCombine(player);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void doiVeHuyDiet(Player player) {
        if (player.combineNew.itemsCombine.size() != 1 || player.inventory.gold < COST_DOI_VE_DOI_DO_HUY_DIET) return;
        Item item = player.combineNew.itemsCombine.get(0);
        if (!item.isDTL() || item.quantity != 1 || item.template.type < 0 || item.template.type > 4) return;
        Item ticket = ItemService.gI().createLegacyItem((short)(2001 + item.template.type));
        ticket.itemOptions.add(new ItemOption(30, 0));
        if (!replaceItems(player, ticket, new int[]{1}, item)) return;
        player.inventory.gold -= COST_DOI_VE_DOI_DO_HUY_DIET;
        sendEffectOpenItem(player, item.template.iconID, ticket.template.iconID);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void epSaoTrangBi(Player player) {
        if (player.combineNew.itemsCombine.size() != 2) return;
        Item gear = player.combineNew.itemsCombine.stream().filter(this::isTrangBiPhaLeHoa).findFirst().orElse(null);
        Item crystal = player.combineNew.itemsCombine.stream().filter(this::isDaPhaLe).findFirst().orElse(null);
        if (gear == null || crystal == null || gear == crystal || gear.quantity != 1) return;
        int stars = counter(gear, 102, MAX_STAR_ITEM), slots = counter(gear, 107, MAX_STAR_ITEM);
        if (stars < 0 || slots < 0 || stars >= slots || !canSocketCrystal(gear, crystal, stars)) return;
        int cost = getGemEpSao(stars), optionId = getOptionDaPhaLe(crystal), bonus = getParamDaPhaLe(crystal);
        if (cost <= 0 || optionId < 0 || bonus <= 0 || player.inventory.gem < cost) return;
        int kind = CrystalStarService.endgameKind(crystal);
        List<ItemOption> additions = stars == 9 ? CrystalStarService.endgameStats(kind, CrystalStarService.endgameValue(crystal))
                : List.of(new ItemOption(optionId, bonus));
        for (ItemOption addition : additions) {
            ItemOption stat = option(gear, addition.optionTemplate.id);
            if (stat != null && ((long)stat.param + addition.param > Integer.MAX_VALUE || stat.param < 0
                    || gear.itemOptions.stream().filter(o -> o.optionTemplate.id == stat.optionTemplate.id).count() != 1)) return;
        }
        int critical = counter(gear, ConstItem.OPTION_CHI_MANG_KHAM, Integer.MAX_VALUE);
        if (critical < 0 || (optionId == 14 && (long)critical + bonus > Integer.MAX_VALUE)) return;
        player.inventory.subGem(cost);
        for (ItemOption addition : additions) {
            ItemOption stat = option(gear, addition.optionTemplate.id);
            if (stat == null) gear.itemOptions.add(new ItemOption(addition)); else stat.param += addition.param;
        }
        if (optionId == 14) {
            ItemOption marker = option(gear, ConstItem.OPTION_CHI_MANG_KHAM);
            if (marker == null) gear.itemOptions.add(new ItemOption(ConstItem.OPTION_CHI_MANG_KHAM, bonus));
            else marker.param += bonus;
        }
        if (stars == 9) {
            gear.itemOptions.add(new ItemOption(ConstItem.OPTION_VIEN_O_10, kind));
            gear.itemOptions.add(new ItemOption(ConstItem.OPTION_CHI_SO_O_10, CrystalStarService.endgameValue(crystal)));
        }
        ItemOption star = option(gear, 102);
        if (star == null) gear.itemOptions.add(new ItemOption(102, 1)); else star.param++;
        InventoryService.gI().subQuantityItemsBag(player, crystal, 1);
        sendEffectSuccessCombine(player);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private Item tenthRecovery(Item gear) {
        if (!isTrangBiPhaLeHoa(gear) || gear.quantity != 1 || counter(gear, 102, 10) != 10
                || counter(gear, 107, 10) != 10 || counter(gear, CUONG_HOA_SPL_OPTION, 10) != 10) return null;
        int kind = counter(gear, ConstItem.OPTION_VIEN_O_10, 8);
        int value = counter(gear, ConstItem.OPTION_CHI_SO_O_10, 25);
        Item recovered = CrystalStarService.recover(kind, value);
        if (recovered == null) return null;
        for (ItemOption stat : CrystalStarService.endgameStats(kind, value))
            if (counter(gear, stat.optionTemplate.id, Integer.MAX_VALUE) < value) return null;
        if (kind == 5 && counter(gear, ConstItem.OPTION_CHI_MANG_KHAM, Integer.MAX_VALUE) < value) return null;
        return recovered;
    }

    private void showRemoveTenthCrystal(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) return;
        Item gear = player.combineNew.itemsCombine.get(0), recovered = tenthRecovery(gear);
        if (recovered == null) {
            baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Chọn trang bị đã khảm viên ở ô 10.", "Đóng");
            return;
        }
        player.combineNew.gemCombine = 100;
        player.combineNew.ratioCombine = 100;
        baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE,
                "Gỡ " + recovered.template.name + "\nGiữ nguyên chỉ số viên, trả về hành trang và khóa giao dịch."
                + "\nChỉ gỡ viên thứ 10; giữ 9 viên trước và lỗ đã cường hóa.\nPhí: 100 ngọc (xanh hoặc hồng), thành công 100%.",
                "Thực hiện", "Từ chối");
    }

    private void removeTenthCrystal(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) return;
        Item gear = player.combineNew.itemsCombine.get(0), recovered = tenthRecovery(gear);
        if (recovered == null || player.inventory.gem < 0 || player.inventory.ruby < 0
                || (long)player.inventory.gem + player.inventory.ruby < 100) return;
        List<Item> staged = InventoryService.gI().copyList(player.inventory.itemsBag);
        Item result = staged.get(player.inventory.itemsBag.indexOf(gear));
        int kind = option(gear, ConstItem.OPTION_VIEN_O_10).param;
        int value = option(gear, ConstItem.OPTION_CHI_SO_O_10).param;
        for (ItemOption stat : CrystalStarService.endgameStats(kind, value)) option(result, stat.optionTemplate.id).param -= value;
        if (kind == 5) option(result, ConstItem.OPTION_CHI_MANG_KHAM).param -= value;
        result.itemOptions.removeIf(o -> o.optionTemplate.id == ConstItem.OPTION_VIEN_O_10
                || o.optionTemplate.id == ConstItem.OPTION_CHI_SO_O_10);
        option(result, 102).param = 9;
        if (!InventoryService.gI().addItemList(staged, recovered, 0)) {
            Service.getInstance().sendThongBao(player, "Hành trang không đủ chỗ nhận viên đã gỡ"); return;
        }
        int ruby = Math.min(player.inventory.ruby, 100);
        player.inventory.subRuby(ruby); player.inventory.subGem(100 - ruby);
        List<Item> bag = player.inventory.itemsBag;
        synchronized (bag) { bag.clear(); bag.addAll(staged); }
        sendEffectSuccessCombine(player);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void phaLeHoaTrangBi(Player player) { phaLeHoaTrangBi(player, 1); }
    private void phaLeHoaTrangBix10(Player player) { phaLeHoaTrangBi(player, 10); }
    private void phaLeHoaTrangBix100(Player player) { phaLeHoaTrangBi(player, 100); }

    private void phaLeHoaTrangBi(Player player, int attempts) {
        if (player.combineNew.itemsCombine.size() != 1) return;
        Item gear = player.combineNew.itemsCombine.get(0);
        if (!isTrangBiPhaLeHoa(gear) || gear.quantity != 1) return;
        int stars = counter(gear, 107, MAX_STAR_ITEM);
        if (stars < 0 || stars >= MAX_STAR_ITEM) return;
        long gold = getGoldPhaLeHoa(stars); int gems = getGemPhaLeHoa(stars);
        long availableGems = (long)player.inventory.gem + (stars == 9 ? player.inventory.ruby : 0);
        if (gold <= 0 || gems <= 0 || player.inventory.gem < 0 || player.inventory.ruby < 0
                || player.inventory.gold < gold * attempts || availableGems < (long)gems * attempts) {
            Service.getInstance().sendThongBao(player, "Không đủ vàng hoặc ngọc để pha lê hóa"); return;
        }
        int used = 0; boolean success = false;
        for (; used < attempts;) {
            player.inventory.gold -= gold;
            int ruby = stars == 9 ? Math.min(player.inventory.ruby, gems) : 0;
            player.inventory.subRuby(ruby); player.inventory.subGem(gems - ruby); used++;
            if (roll(getRatioPhaLeHoa(stars), 400)) {
                ItemOption star = option(gear, 107);
                if (star == null) gear.itemOptions.add(new ItemOption(107, stars + 1)); else star.param++;
                success = true; break;
            }
        }
        if (success) {
            sendEffectSuccessCombine(player);
            if (stars + 1 >= 7) {
                ServerNotify.gI().notify("Chúc mừng " + player.name + " vừa pha lê hóa thành công " + gear.template.name + " lên " + (stars + 1) + " sao pha lê");
                ServerLog.logCombine(player.name, gear.template.name, stars + 1);
            }
        } else sendEffectFailCombine(player);
        Service.getInstance().sendThongBao(player, "Bạn đã đập " + used + " lần");
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    boolean roll(float chance, int total) { return Util.isTrue(chance, total); }

    private ItemOption option(Item item, int id) {
        return item.itemOptions.stream().filter(o -> o.optionTemplate != null && o.optionTemplate.id == id).findFirst().orElse(null);
    }

    private int counter(Item item, int id, int maximum) {
        List<ItemOption> options = item.itemOptions.stream().filter(o -> o.optionTemplate != null && o.optionTemplate.id == id).toList();
        if (options.size() > 1) return -1;
        int value = options.isEmpty() ? 0 : options.get(0).param;
        return value < 0 || value > maximum ? -1 : value;
    }

    private ItemOption upgradeStat(Item item) {
        return item.itemOptions.stream().filter(o -> o.optionTemplate != null && switch (o.optionTemplate.id) {
            case 47, 6, 0, 7, 14, 22, 23 -> true;
            default -> false;
        }).findFirst().orElse(null);
    }

    private void nhapNgocRong(Player player) {
        if (player.combineNew.itemsCombine.size() != 1) return;
        Item source = player.combineNew.itemsCombine.get(0);
        int id = source.template.behaviorId(), target;
        long cost = 0;
        if (id > 14 && id <= 20) target = id - 1;
        else if (id == 14 || id == 926) { target = 925; cost = 500000000L; }
        else return;
        if (source.quantity < 7 || player.inventory.gold < cost) return;
        Item reward = ItemService.gI().createLegacyItem((short)target);
        if (id == 926) reward.itemOptions.add(new ItemOption(93, 70));
        if (!replaceItems(player, reward, new int[]{7}, source)) return;
        player.inventory.subGold(cost);
        sendEffectCombineDB(player, reward.template.iconID);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void nangCapSKH(Player player) {
        List<Item> items = player.combineNew.itemsCombine;
        if (items.size() != 3 || player.inventory.gold < 2000000000L) return;
        Item gear = items.stream().filter(i -> i.itemOptions.stream().anyMatch(o -> o.optionTemplate.id >= 127 && o.optionTemplate.id <= 135)).findFirst().orElse(null);
        Item material = items.stream().filter(this::isHuyDiet).findFirst().orElse(null);
        Item stone = items.stream().filter(i -> i.template.behaviorId() == 1314).findFirst().orElse(null);
        if (gear == null || material == null || stone == null || gear == material || gear == stone || gear.quantity != 1) return;
        List<ItemOption> levels = gear.itemOptions.stream().filter(o -> o.optionTemplate.id >= 127 && o.optionTemplate.id <= 135).toList();
        if (levels.size() != 1 || levels.get(0).param < 0 || levels.get(0).param >= 10) return;
        if (gear.itemOptions.stream().anyMatch(o -> o.optionTemplate.id >= 136 && o.optionTemplate.id <= 144
                && (o.param < 0 || o.param > Integer.MAX_VALUE - 10))) return;
        if (roll(50, 100)) {
            for (ItemOption option : gear.itemOptions) {
                if (option.optionTemplate.id >= 127 && option.optionTemplate.id <= 135) option.param++;
                else if (option.optionTemplate.id >= 136 && option.optionTemplate.id <= 144) option.param += 10;
            }
            sendEffectSuccessCombine(player);
        } else sendEffectFailCombine(player);
        InventoryService.gI().subQuantityItemsBag(player, material, 1);
        InventoryService.gI().subQuantityItemsBag(player, stone, 1);
        player.inventory.subGold(2000000000L);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    private void nangCapVatPham(Player player) {
        List<Item> items = player.combineNew.itemsCombine;
        if (items.size() < 2 || items.size() > 3) return;
        List<Item> gears = items.stream().filter(i -> i.template.type >= 0 && i.template.type < 5).toList();
        List<Item> stones = items.stream().filter(i -> i.template.type == 14).toList();
        Item protection = items.stream().filter(i -> i.template.behaviorId() == 987).findFirst().orElse(null);
        if (gears.size() != 1 || stones.size() != 1 || items.size() == 3 && protection == null) return;
        Item gear = gears.get(0), stone = stones.get(0);
        if (!isCoupleItemNangCapCheck(gear, stone) || gear.quantity != 1) return;
        int level = counter(gear, 72, MAX_LEVEL_ITEM);
        ItemOption stat = upgradeStat(gear);
        if (level < 0 || level >= MAX_LEVEL_ITEM || stat == null || stat.param < 0) return;
        int cost = getGoldNangCapDo(level), count = getCountDaNangCapDo(level), shields = getCountDaBaoVe(level);
        if (player.inventory.gold < cost || stone.quantity < count || protection != null && protection.quantity < shields) return;
        ItemOption secondary = gear.itemOptions.stream().filter(o -> o.optionTemplate.id == 27 || o.optionTemplate.id == 28).findFirst().orElse(null);
        ItemOption levelOption = option(gear, 72);
        player.inventory.gold -= cost;
        if (roll(getTileNangCapDo(level), 100)) {
            stat.param = (int)Math.min(Integer.MAX_VALUE, (long)stat.param + (stat.optionTemplate.id == 14 ? 1 : (long)stat.param * 10 / 100));
            if (secondary != null) secondary.param = (int)Math.min(Integer.MAX_VALUE, (long)secondary.param * 110 / 100);
            if (levelOption == null) gear.itemOptions.add(new ItemOption(72, 1)); else levelOption.param++;
            sendEffectSuccessCombine(player);
        } else {
            if ((level == 2 || level == 4 || level == 6) && protection == null) {
                stat.param -= stat.optionTemplate.id == 14 ? 1 : (long)stat.param * 15 / 100;
                if (secondary != null) secondary.param -= (long)secondary.param * 15 / 100;
                levelOption.param--;
            }
            sendEffectFailCombine(player);
        }
        if (protection != null) InventoryService.gI().subQuantityItemsBag(player, protection, shields);
        InventoryService.gI().subQuantityItemsBag(player, stone, count);
        InventoryService.gI().sendItemBags(player); Service.getInstance().sendMoney(player); reOpenItemCombine(player);
    }

    // --------------------------------------------------------------------------
    private boolean isCoupleItemNangCapCheck(Item trangBi, Item daNangCap) {
        if (trangBi != null && daNangCap != null) {
            if (trangBi.template.type == 0 && daNangCap.template.behaviorId() == 223) {
                return true;
            } else if (trangBi.template.type == 1 && daNangCap.template.behaviorId() == 222) {
                return true;
            } else if (trangBi.template.type == 2 && daNangCap.template.behaviorId() == 224) {
                return true;
            } else if (trangBi.template.type == 3 && daNangCap.template.behaviorId() == 221) {
                return true;
            } else if (trangBi.template.type == 4 && daNangCap.template.behaviorId() == 220) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    /**
     * Hiệu ứng mở item
     *
     * @param player
     */
    public void sendEffectOpenItem(Player player, short icon1, short icon2) {
        Message msg;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(OPEN_ITEM);
            msg.writer().writeShort(icon1);
            msg.writer().writeShort(icon2);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    /**
     * Hiệu ứng đập đồ thành công
     *
     * @param player
     */
    public void sendEffectSuccessCombine(Player player) {
        Message msg;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(COMBINE_SUCCESS);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void sendeffcombine7(Player player, short iconIdWhenSucces, int idNpc) {
        Message msg;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(8);
            msg.writer().writeShort(iconIdWhenSucces);
            msg.writer().writeShort(idNpc);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    private void sendEffectCombine(Player player) {
        Message msg;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(8);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Hiệu ứng đập đồ thất bại
     *
     * @param player
     */
    private void sendEffectFailCombine(Player player) {
        Message msg;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(COMBINE_FAIL);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    /**
     * Gửi lại danh sách đồ trong tab combine
     *
     * @param player
     */
    public void reOpenItemCombine(Player player) {
        player.combineNew.itemsCombine.removeIf(item -> item == null || !item.isNotNullItem()
                || item.quantity <= 0 || !player.inventory.itemsBag.contains(item));
        Message msg;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(REOPEN_TAB_COMBINE);
            msg.writer().writeByte(player.combineNew.itemsCombine.size());
            for (Item it : player.combineNew.itemsCombine) {
                for (int j = 0; j < player.inventory.itemsBag.size(); j++) {
                    if (it == player.inventory.itemsBag.get(j)) {
                        msg.writer().writeByte(j);
                    }
                }
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    /**
     * Hiệu ứng ghép ngọc rồng
     *
     * @param player
     * @param icon
     */
    private void sendEffectCombineDB(Player player, short icon) {
        Message msg;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(COMBINE_DRAGON_BALL);
            msg.writer().writeShort(icon);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    // --------------------------------------------------------------------------Ratio,
    private int getCountDaBaoVe(int level) {
        return level + 1;
    }

    // cost combine
    private int getRatioDaMayMan(int id) {
        switch (id) {
            case 1079:
                return 10;
            case 1080:
                return 20;
            case 1081:
                return 30;
            case 1082:
                return 40;
            case 1083:
                return 50;
        }
        return 0;
    }

    private int getRatioDaNangCap(int id) {
        switch (id) {
            case 1074:
                return 10;
            case 1075:
                return 20;
            case 1076:
                return 30;
            case 1077:
                return 40;
            case 1078:
                return 50;
        }
        return 0;
    }

    private int getGoldPhaLeHoa(int star) {
        switch (star) {
            case 0:
                return 5000000;
            case 1:
                return 10000000;
            case 2:
                return 20000000;
            case 3:
                return 40000000;
            case 4:
                return 60000000;
            case 5:
                return 90000000;
            case 6:
                return 120000000;
            case 7:
            case 8:
                return 200000000;
            case 9:
                return 500000000;
        }
        return 0;
    }

    private float getRatioPhaLeHoa(int star) {
        switch (star) {
            case 0:
                return 79f;
            case 1:
                return 49f;
            case 2:
                return 19f;
            case 3:
                return 4f;
            case 4:
                return 1f;
            case 5:
                return 1f;
            case 6:
                return 1f;
            case 7:
            case 8:
            case 9:
                return 0.5f;
        }
        return 0;
    }
    /// so sao pha le

    private int getGemPhaLeHoa(int star) {
        switch (star) {
            case 0:
                return 10;
            case 1:
                return 20;
            case 2:
                return 30;
            case 3:
                return 40;
            case 4:
                return 50;
            case 5:
                return 60;
            case 6:
                return 70;
            case 7:
            case 8:
                return 80;
            case 9:
                return 50;
        }
        return 0;
    }

    private int getGemEpSao(int star) {
        switch (star) {
            case 0:
                return 1;
            case 1:
                return 2;
            case 2:
                return 5;
            case 3:
                return 10;
            case 4:
                return 25;
            case 5:
                return 50;
            case 6:
                return 100;
            case 7:
            case 8:
            case 9:
                return 200;
        }
        return 0;
    }

    private int getTileNangCapDo(int level) {
        switch (level) {
            case 0:
                return 80;
            case 1:
                return 50;
            case 2:
                return 20;
            case 3:
                return 10;
            case 4:
                return 7;
            case 5:
                return 3;
            case 6:
                return 1;
        }
        return 0;
    }

    private int getCountDaNangCapDo(int level) {
        switch (level) {
            case 0:
                return 3;
            case 1:
                return 7;
            case 2:
                return 11;
            case 3:
                return 17;
            case 4:
                return 23;
            case 5:
                return 35;
            case 6:
                return 50;
        }
        return 0;
    }

    private int lvbt(Item bongtai) {
        switch (bongtai.template.behaviorId()) {
            case 454:
                return 1;
            case 921:
                return 2;
        }
        return 0;

    }

    private int getGoldNangCapDo(int level) {
        switch (level) {
            case 0:
                return 10000;
            case 1:
                return 70000;
            case 2:
                return 300000;
            case 3:
                return 1500000;
            case 4:
                return 7000000;
            case 5:
                return 23000000;
            case 6:
                return 100000000;
        }
        return 0;
    }

    // --------------------------------------------------------------------------check
    public boolean isAngelClothes(int id) {
        if (id >= 1048 && id <= 1062) {
            return true;
        }
        return false;
    }

    public boolean isDestroyClothes(int id) {
        id = nro.models.item.ItemIdAliases.behaviorId(id);
        if (id >= 650 && id <= 662) {
            return true;
        }
        return false;
    }

    private String getTypeTrangBi(int type) {
        switch (type) {
            case 0:
                return "Áo";
            case 1:
                return "Quần";
            case 2:
                return "Găng";
            case 3:
                return "Giày";
            case 4:
                return "Nhẫn";
        }
        return "";
    }

    public boolean isManhTrangBi(Item it) {
        switch (it.template.behaviorId()) {
            case 1066:
            case 1067:
            case 1068:
            case 1069:
            case 1070:
                return true;
        }
        return false;
    }

    public boolean isCraftingRecipe(int id) {
        switch (id) {
            case 1071:
            case 1072:
            case 1073:
            case 1084:
            case 1085:
            case 1086:
                return true;
        }
        return false;
    }

    public int getRatioCraftingRecipe(int id) {
        switch (id) {
            case 1071:
                return 0;
            case 1072:
                return 0;
            case 1073:
                return 0;
            case 1084:
                return 10;
            case 1085:
                return 10;
            case 1086:
                return 10;
        }
        return 0;
    }

    public boolean isUpgradeStone(int id) {
        switch (id) {
            case 1074:
            case 1075:
            case 1076:
            case 1077:
            case 1078:
                return true;
        }
        return false;
    }

    public int getRatioUpgradeStone(int id) {
        switch (id) {
            case 1074:
                return 10;
            case 1075:
                return 20;
            case 1076:
                return 30;
            case 1077:
                return 40;
            case 1078:
                return 50;
        }
        return 0;
    }

    public boolean isLuckyStone(int id) {
        switch (id) {
            case 1079:
            case 1080:
            case 1081:
            case 1082:
            case 1083:
                return true;
        }
        return false;
    }

    private int getGoldnangbt(int lvbt) {
        return GOLD_BONG_TAI2;
    }

    private int getgemdnangbt(int lvbt) {
        return GEM_BONG_TAI2;
    }

    private int getcountmvbtnangbt(int lvbt) {
        return 9999;
    }

    private boolean checkBongTaiNangCap(Item item) {
        if (item.template.behaviorId() == 454) {
            return true;
        }
        return false;
    }

    public int getRatioLuckyStone(int id) {
        switch (id) {
            case 1079:
                return 10;
            case 1080:
                return 20;
            case 1081:
                return 30;
            case 1082:
                return 40;
            case 1083:
                return 50;
        }
        return 0;
    }

    private boolean isCoupleItemNangCap(Item item1, Item item2) {
        Item trangBi = null;
        Item daNangCap = null;
        if (item1 != null && item1.isNotNullItem()) {
            if (item1.template.type < 5) {
                trangBi = item1;
            } else if (item1.template.type == 14) {
                daNangCap = item1;
            }
        }
        if (item2 != null && item2.isNotNullItem()) {
            if (item2.template.type < 5) {
                trangBi = item2;
            } else if (item2.template.type == 14) {
                daNangCap = item2;
            }
        }
        if (trangBi != null && daNangCap != null) {
            if (trangBi.template.type == 0 && daNangCap.template.behaviorId() == 223) {
                return true;
            } else if (trangBi.template.type == 1 && daNangCap.template.behaviorId() == 222) {
                return true;
            } else if (trangBi.template.type == 2 && daNangCap.template.behaviorId() == 224) {
                return true;
            } else if (trangBi.template.type == 3 && daNangCap.template.behaviorId() == 221) {
                return true;
            } else if (trangBi.template.type == 4 && daNangCap.template.behaviorId() == 220) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isDaPhaLe(Item item) {
        return item != null && item.isNotNullItem() && (item.template.type == 30
                ? crystalOption(item) != null : item.template.behaviorId() >= 14 && item.template.behaviorId() <= 20);
    }

    private ItemOption crystalOption(Item item) {
        int id = item.template.behaviorId(), expected = -1;
        if (id >= 441 && id <= 447) expected = 95 + id - 441;
        else if (id >= ConstItem.SPL_CAP_2_FIRST && id < ConstItem.SPL_CAP_2_FIRST + 7)
            expected = 95 + id - ConstItem.SPL_CAP_2_FIRST;
        else if (id == 964) expected = 14;
        else if (id == 965) expected = ConstItem.OPTION_NE_CHI_MANG;
        else if (shinyCrystal(item)) {
            int color = id - ConstItem.SPL_LAP_LANH_FIRST;
            expected = color < 7 ? 95 + color : color == 7 ? 14 : ConstItem.OPTION_NE_CHI_MANG;
        }
        if (expected != -1) {
            int statId = expected;
            List<ItemOption> stats = item.itemOptions.stream().filter(o -> o != null && o.optionTemplate != null
                    && o.optionTemplate.id == statId && o.param > 0).toList();
            return stats.size() == 1 ? stats.get(0) : null;
        }
        return item.itemOptions.stream().filter(o -> o != null && o.optionTemplate != null && o.param > 0
                && switch (o.optionTemplate.id) {
                    case 14, 50, 77, 103, 80, 81, 94, 108, 95, 96, 97, 98, 99, 100, 101,
                            ConstItem.OPTION_NE_CHI_MANG, ConstItem.OPTION_SAT_THUONG_CUOI -> true;
                    default -> false;
                }).findFirst().orElse(null);
    }

    public boolean isDTL(Item item) {
        if (item.template == null) {
            return false;
        }
        if (item.template.behaviorId() == 555 || item.template.behaviorId() == 556 || item.template.behaviorId() == 562 || item.template.behaviorId() == 563
                || item.template.behaviorId() == 561) {
            return true;
        }
        if (item.template.behaviorId() == 559 || item.template.behaviorId() == 560 || item.template.behaviorId() == 566 || item.template.behaviorId() == 567
                || item.template.behaviorId() == 561) {
            return true;
        }
        if (item.template.behaviorId() == 557 || item.template.behaviorId() == 558 || item.template.behaviorId() == 564 || item.template.behaviorId() == 565
                || item.template.behaviorId() == 561) {
            return true;
        }
        return false;
    }

    public boolean isHuyDiet(Item item) {
        if (item.template == null) {
            return false;
        }
        if (item.template.behaviorId() >= 650 && item.template.behaviorId() <= 662) {
            return true;
        }
        return false;
    }
    /// type để đục lỗ

    private boolean isTrangBiPhaLeHoa(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (item.template.type >= 0 && item.template.type < 5 || item.template.type == 32) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isTrangBiGoc(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (isDoLuongLong(item) || isDoJean(item) || isDoZelot(item) || isDoThanXD(item) || isDoThanTD(item)
                    || isDoThanNM(item)) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isTrangBiChuyenHoa(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (isDoThanXD(item) || isDoThanTD(item) || isDoThanNM(item)) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isCheckTrungTypevsGender(Item item, Item item2) {
        if (item != null && item.isNotNullItem() && item2 != null && item2.isNotNullItem()) {
            if (item.template.type == item2.template.type && item.template.gender == item2.template.gender) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isDoLuongLong(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (item.template.behaviorId() == 241 || item.template.behaviorId() == 253 || item.template.behaviorId() == 265 || item.template.behaviorId() == 277
                    || item.template.behaviorId() == 281) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isDoZelot(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (item.template.behaviorId() == 241 - 4 || item.template.behaviorId() == 253 - 4 || item.template.behaviorId() == 265 - 4
                    || item.template.behaviorId() == 277 - 4 || item.template.behaviorId() == 281) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isDoJean(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (item.template.behaviorId() == 241 - 8 || item.template.behaviorId() == 253 - 8 || item.template.behaviorId() == 265 - 8
                    || item.template.behaviorId() == 277 - 8 || item.template.behaviorId() == 281) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isDoThanXD(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (item.template.behaviorId() == 559 || item.template.behaviorId() == 560 || item.template.behaviorId() == 566 || item.template.behaviorId() == 567
                    || item.template.behaviorId() == 561) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isDoThanTD(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (item.template.behaviorId() == 559 - 4 || item.template.behaviorId() == 560 - 4 || item.template.behaviorId() == 566 - 4
                    || item.template.behaviorId() == 567 - 4 || item.template.behaviorId() == 561) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean isDoThanNM(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (item.template.behaviorId() == 559 - 2 || item.template.behaviorId() == 560 - 2 || item.template.behaviorId() == 566 - 2
                    || item.template.behaviorId() == 567 - 2 || item.template.behaviorId() == 561) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean issachTuyetKy(Item item) {
        if (item != null && item.isNotNullItem()) {
            if (item.template.type == 35) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean checkHaveOption(Item item, int viTriOption, int idOption) {
        if (item != null && item.isNotNullItem()) {
            if (viTriOption >= 0 && viTriOption < item.itemOptions.size() && item.itemOptions.get(viTriOption).optionTemplate.id == idOption) {
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private int getParamDaPhaLe(Item daPhaLe) {
        if (daPhaLe.template.type == 30) {
            ItemOption option = crystalOption(daPhaLe);
            return option == null ? -1 : option.param;
        }
        switch (daPhaLe.template.behaviorId()) {
            case 20:
                return 5; // +5%hp
            case 19:
                return 5; // +5%ki
            case 18:
                return 5; // +5%hp/30s
            case 17:
                return 5; // +5%ki/30s
            case 16:
                return 3; // +3%sđ
            case 15:
                return 2; // +2%giáp
            case 14:
                return 2; // +2%né đòn
            default:
                return -1;
        }
    }

    private int getOptionDaPhaLe(Item daPhaLe) {
        if (daPhaLe.template.type == 30) {
            ItemOption option = crystalOption(daPhaLe);
            return option == null ? -1 : option.optionTemplate.id;
        }
        switch (daPhaLe.template.behaviorId()) {
            case 20:
                return 77;
            case 19:
                return 103;
            case 18:
                return 80;
            case 17:
                return 81;
            case 16:
                return 50;
            case 15:
                return 94;
            case 14:
                return 108;
            default:
                return -1;
        }
    }

    /**
     * Trả về id item c0
     *
     * @param gender
     * @param type
     * @return
     */
    private int getTempIdItemC0(int gender, int type) {
        if (type == 4) {
            return 12;
        }
        switch (gender) {
            case 0:
                switch (type) {
                    case 0:
                        return 0;
                    case 1:
                        return 6;
                    case 2:
                        return 21;
                    case 3:
                        return 27;
                }
                break;
            case 1:
                switch (type) {
                    case 0:
                        return 1;
                    case 1:
                        return 7;
                    case 2:
                        return 22;
                    case 3:
                        return 28;
                }
                break;
            case 2:
                switch (type) {
                    case 0:
                        return 2;
                    case 1:
                        return 8;
                    case 2:
                        return 23;
                    case 3:
                        return 29;
                }
                break;
        }
        return -1;
    }

    // Trả về tên đồ c0
    private String getNameItemC0(int gender, int type) {
        if (type == 4) {
            return "Rada cấp 1";
        }
        switch (gender) {
            case 0:
                switch (type) {
                    case 0:
                        return "Áo vải 3 lỗ";
                    case 1:
                        return "Quần vải đen";
                    case 2:
                        return "Găng thun đen";
                    case 3:
                        return "Giầy nhựa";
                }
                break;
            case 1:
                switch (type) {
                    case 0:
                        return "Áo sợi len";
                    case 1:
                        return "Quần sợi len";
                    case 2:
                        return "Găng sợi len";
                    case 3:
                        return "Giầy sợi len";
                }
                break;
            case 2:
                switch (type) {
                    case 0:
                        return "Áo vải thô";
                    case 1:
                        return "Quần vải thô";
                    case 2:
                        return "Găng vải thô";
                    case 3:
                        return "Giầy vải thô";
                }
                break;
        }
        return "";
    }

    // --------------------------------------------------------------------------Text
    // tab combine
    private String getTextTopTabCombine(int type) {
        switch (type) {
            case EP_SAO_TRANG_BI:
                return "Ta sẽ phù phép\ncho trang bị của ngươi\ntrở lên mạnh mẽ";
            case PHA_LE_HOA_TRANG_BI:
            case PHA_LE_HOA_TRANG_BI_X10:
                return "Ta sẽ phù phép\ncho trang bị của ngươi\ntrở thành trang bị pha lê";
            case NHAP_NGOC_RONG:
                return "Ta sẽ phù phép\ncho 7 viên Ngọc Rồng\nthành 1 viên Ngọc Rồng cấp cao";
            case CHE_TAO_DO_THIEN_SU:
                return "Whis Đã Ban phép cho ta";
            // START_ SÁCH TUYỆT KỸ //
            case GIAM_DINH_SACH:
                return "Ta sẽ phù phép\ngiám định sách đó cho ngươi";
            case TAY_SACH:
                return "Ta sẽ phù phép\ntẩy sách đó cho ngươi";
            case NANG_CAP_SACH_TUYET_KY:
                return "Ta sẽ phù phép\nnâng cấp Sách Tuyệt Kỹ cho ngươi";
            case PHUC_HOI_SACH:
                return "Ta sẽ phù phép\nphục hồi sách cho ngươi";
            case PHAN_RA_SACH:
                return "Ta sẽ phù phép\nphân rã sách cho ngươi";
            // END _ SÁCH TUYỆT KỸ //

            case NANG_CAP_VAT_PHAM:
                return "Ta sẽ phù phép\ncho trang bị của ngươi\ntrở lên mạnh mẽ";
            case NANG_CAP_SKH:
                return "Ta sẽ nâng cấp\ncho trang bị của ngươi\ntrở lên mạnh mẽ";
            case NANG_CAP_DO_TL:
                return "Ta sẽ nâng cấp\ncho trang bị của ngươi\ntrở lên mạnh mẽ";
            case DOI_VE_HUY_DIET:
                return "Ta sẽ đưa ngươi 1 vé đổi đồ\nhủy diệt, đổi lại ngươi phải đưa ta\n 1 món đồ thần linh tương ứng";
            case DAP_SET_KICH_HOAT:
                return "Ta sẽ giúp ngươi chuyển hóa\n1 món đồ hủy diệt\nthành 1 món đồ kích hoạt";
            case DOI_HOP_QUA_HALLOWEEN:
                return "Ta sẽ giúp ngươi đổi các vật phẩm sự kiện\nthành một phần quà vô cùng giá trị";
            // case DOI_MANH_KICH_HOAT:
            // return "Ta sẽ giúp ngươi biến hóa\nviên ngọc 1 sao và 1 món đồ\nthần linh
            // thành mảnh kích hoạt";
            case DAP_SET_KICH_HOAT_CAO_CAP:
                return "Ta sẽ giúp ngươi chuyển hóa\n2 món đồ hủy diệt (đủ 2 loại khác nhau)\nthành 1 món đồ kích hoạt cao cấp";
            case GIA_HAN_CAI_TRANG:
                return "Ta sẽ phù phép\n cho trang bị của mi\n thêm hạn sử dụng";
            case NANG_CAP_DO_THIEN_SU:
                return "Nâng cấp\n trang bị thiên sứ";
            case NANG_CAP_BONG_TAI:
                return "Ta sẽ phù phép\ncho bông tai Porata của ngươi\nthành cấp 2";
            case MO_CHI_SO_BONG_TAI:
                return "Ta sẽ phù phép\ncho bông tai Porata cấp 2 của ngươi\ncó 1 chỉ số ngẫu nhiên";
            case CHUYEN_HOA_BANG_NGOC:
            case CHUYEN_HOA_BANG_VANG:
                return "Lưu ý trang bị mới\nphải hơn trang bị gốc\n1 bậc";

            // START _ NEW PHA LÊ HÓA //
            case NANG_CAP_SAO_PHA_LE:
                return "Ta sẽ phù phép\nnâng cấp Sao Pha Lê\nthành cấp 2";
            case DANH_BONG_SAO_PHA_LE:
                return "Đánh bóng\nSao pha lê cấp 2";
            case CUONG_HOA_LO_SAO_PHA_LE:
                return "Cường hóa\nÔ Sao Pha lê";
            case GO_SAO_PHA_LE_10:
                return "Gỡ viên khảm ở ô 10, giữ nguyên chỉ số viên";
            case TAO_DA_HEMATILE:
                return "Ta sẽ phù phép\n"
                        + "tạo đá Hematite";
            // END _ NEW PHA LÊ HÓA //
            default:
                return "";
        }
    }

    private String getTextInfoTabCombine(int type) {
        switch (type) {
            case EP_SAO_TRANG_BI:
                return "Chọn trang bị có ô trống và viên khảm\nKhảm viên mới cộng chỉ số vào đồ\n"
                        + "7 ô đầu khảm như bình thường\nÔ 8–10 phải đục và cường hóa trước\n"
                        + "Ô 8–9: SPL lấp lánh/Ngọc Rồng thường\nÔ 10: Ngọc Rồng Xanh/SPL Ánh Kim\nKhảm mỗi ô 8–10 tốn 200 ngọc xanh";
            case PHA_LE_HOA_TRANG_BI:
                return "Bước 1: Chọn trang bị để đục thêm ô\nSau đó chọn 'Nâng cấp'\n"
                        + "Đục lỗ chỉ tạo ô trống, chưa cộng chỉ số\nĐục tối đa 10 ô, cường hóa lần lượt ô 8–10\n"
                        + "Ô 8–10 chưa cường hóa thì chưa khảm được\n7 ô đầu khảm như bình thường";
            case PHA_LE_HOA_TRANG_BI_X10:
                return "Chọn trang bị\n(Áo, quần, găng, giày hoặc rađa)\nSau đó chọn 'Nâng cấp'\n Khi nâng cấp thành công hoặc đủ 5 lần thì sẽ dừng lại";
            case NHAP_NGOC_RONG:
                return "Vào hành trang\nChọn 7 viên ngọc cùng sao\nSau đó chọn 'Làm phép'";
            case CHE_TAO_DO_THIEN_SU:
                return "Vào hành trang\nChọn 99 Công thức theo Hành tinh\nkèm 99 đá thiên sứ\n và 999 mảnh thiên sứ\n "
                        + "sẽ cho ra đồ thiên sứ từ 0-15% chỉ số"
                        + "\n(Có tỉ lệ thêm dòng chỉ số ẩn)"
                        + "\nSau đó chọn 'Nâng Cấp'";
            // START_ SÁCH TUYỆT KỸ //
            case GIAM_DINH_SACH:
                return "Vào hành trang chọn\n1 sách cần giám định";
            case TAY_SACH:
                return "Vào hành trang chọn\n1 sách cần tẩy";
            case NANG_CAP_SACH_TUYET_KY:
                return "Vào hành trang chọn\nSách Tuyệt Kỹ 1 cần nâng cấp và 10 Kìm bấm giấy";
            case PHUC_HOI_SACH:
                return "Vào hành trang chọn\nCác Sách Tuyệt Kỹ cần phục hồi";
            case PHAN_RA_SACH:
                return "Vào hành trang chọn\n1 sách cần phân rã";
            // END _ SÁCH TUYỆT KỸ //
            case NANG_CAP_SKH:
                return "Vào hành trang chọn\n1 món kích hoạt, một món Hủy Diệt và\nmột đá nâng cấp SKH";
            case NANG_CAP_DO_TL:
                return "Vào hành trang\nChọn 3 trang bị thần linh\n(Áo,quần,găng,giày hoặc rada)\nđể nâng cấp\n"
                        + "Sau đó chọn 'Nâng cấp'";
            case NANG_CAP_VAT_PHAM:
                return "Vào hành trang\nChọn trang bị\n(Áo,quần,găng,giày hoặc rada)\nChọn loại đá để nâng cấp\n"
                        + "Sau đó chọn 'Nâng cấp'";
            case DOI_VE_HUY_DIET:
                return "Vào hành trang\nChọn món đồ thần linh tương ứng\n(Áo, quần, găng, giày hoặc nhẫn)\nSau đó chọn 'Đổi'";
            case DAP_SET_KICH_HOAT:
                return "Vào hành trang\nChọn món đồ hủy diệt tương ứng\n(Áo, quần, găng, giày hoặc nhẫn)\n(Có thể thêm 1 món đồ thần linh bất kỳ để tăng tỉ lệ)\nSau đó chọn 'Đập'";
            case DOI_HOP_QUA_HALLOWEEN:
                return "Số lượng cần đổi quà bao gồm\n999 bí kiếp 99 bí ngô 99 súp bí hắc ám 10 Hamburger sâu và 30 kẹo 1 mắt. \nSau đó chọn 'Đập'";

            // case DOI_MANH_KICH_HOAT:
            // return "Vào hành trang\nChọn món đồ thần linh tương ứng\n(Áo, quần, găng,
            // giày hoặc nhẫn)\nSau đó chọn 'Đổi'";
            case DAP_SET_KICH_HOAT_CAO_CAP:
                return "Vào hành trang\nChọn 2 món đồ hủy diệt khác nhau\n(Áo, quần, găng, giày hoặc nhẫn)\nSau đó chọn 'Đập'";
            case GIA_HAN_CAI_TRANG:
                return "Vào hành trang \n Chọn cải trang có hạn sử dụng \n Chọn thẻ gia hạn \n Sau đó chọn gia hạn";
            case NANG_CAP_DO_THIEN_SU:
                return "Cần 1 công thức\nTrang bị thiên sứ\nĐá nâng cấp (tùy chọn)\nĐá may mắn (tùy chọn)";
            case NANG_CAP_BONG_TAI:
                return "Vào hành trang\nChọn bông tai Porata\nChọn mảnh bông tai để nâng cấp, số lượng\n9999 cái\nSau đó chọn 'Nâng cấp'";
            case MO_CHI_SO_BONG_TAI:
                return "Vào hành trang\nChọn bông tai Porata\nChọn mảnh hồn bông tai số lượng 99 cái\nvà đá xanh lam để nâng cấp\nSau đó chọn 'Nâng cấp'";
            case CHUYEN_HOA_BANG_NGOC:
            case CHUYEN_HOA_BANG_VANG:
                return "Vào hành trang\nChọn trang bị gốc\n(Áo,quần,găng,giày hoặc rada)\ntừ cấp[+4] trở lên\nChọn tiếp trang bị mới\nchưa nâng cấp cần nhập thể\nsau đó chọn 'Nâng cấp'";
            // START _ NEW PHA LÊ HÓA //
            case NANG_CAP_SAO_PHA_LE:
                return "Chọn 1 Hematite và 1 sao pha lê cấp 1\nNâng lên cấp 2 giữ nguyên chỉ số\n"
                        + "Cấp 2 dùng để đánh bóng, chưa khảm\nCó thể thêm 1 Đá bảo vệ:\n"
                        + "tăng tỉ lệ từ 30% lên 50%\nSau đó chọn 'Nâng cấp'";
            case DANH_BONG_SAO_PHA_LE:
                return "Chọn 2 SPL cấp 2 cùng màu, cùng chỉ số\nChọn thêm 1 đá mài rồi 'Đánh bóng'\n"
                        + "Thành công nhận 1 SPL lấp lánh\nChỉ số cao hơn, dùng khảm ô 8–9\n"
                        + "Ô cần khảm phải đục và cường hóa trước\nKhảm vào đồ mới cộng chỉ số";
            case CUONG_HOA_LO_SAO_PHA_LE:
                return "Chọn trang bị đã đục ô cần cường hóa\nChọn 1 Hematite và 1 dùi đục\n"
                        + "Cường hóa lần lượt ô 8 → 9 → 10\nMỗi lượt mở quyền khảm thêm 1 ô\n"
                        + "Chưa tự tăng chỉ số trang bị\nSau đó vào Ép sao trang bị để khảm";
            case GO_SAO_PHA_LE_10:
                return "Chọn 1 trang bị đã khảm đủ 10 viên\nGỡ ô 10 tốn 100 ngọc, thành công 100%\nViên được trả lại đúng chỉ số và khóa giao dịch";
            case TAO_DA_HEMATILE:
                return "Vào hành trang\n"
                        + "Chọn đủ 5 sao pha lê cấp 2 (có thể khác màu)\n"
                        + "Chọn 'Tạo đá Hematite'\nHematite dùng nâng SPL và cường hóa ô 8–10\n"
                        + "Chỉ là nguyên liệu, không tự tăng chỉ số\nMua thêm nguyên liệu tại Santa";
            // END _ NEW PHA LÊ HÓA //
            default:
                return "";
        }
    }

}
