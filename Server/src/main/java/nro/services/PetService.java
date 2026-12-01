package nro.services;

import nro.consts.ConstItem;
import nro.consts.ConstPlayer;
import nro.models.item.Item;
import nro.models.item.ItemIdAliases;
import nro.models.item.ItemOption;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.utils.SkillUtil;
import nro.utils.Util;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class PetService {

    private static PetService i;

    public static PetService gI() {
        if (i == null) {
            i = new PetService();
        }
        return i;
    }

    public void createNormalPet(Player player, int gender, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, false, false, false, false, (byte) gender);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (Exception e) {
            }
        }).start();
    }

    public void createNormalPet(Player player, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, false, false, false, false);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (Exception e) {
            }
        }).start();
    }

    public void createMabuPet(Player player, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, true, false, false, false, false, false);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Oa oa oa...");
            } catch (Exception e) {
            }
        }).start();
    }

    public void createMabuPet(Player player, int gender, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, true, false, false, false, false, false, (byte) gender);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Oa oa oa...");
            } catch (Exception e) {
            }
        }).start();
    }

    public void createPetBulo(Player player, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, true, false, false, false, false);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (InterruptedException ex) {
                System.out.println("Lỗi tại đây");
            }
        }).start();
    }

    public void createPetBulo(Player player, int gender, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, true, false, false, false, false, (byte) gender);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (Exception e) {
            }
        }).start();
    }

    public void createPetCellBao(Player player, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, true, false, false, false);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (InterruptedException ex) {
                System.out.println("Lỗi tại đây");
            }
        }).start();
    }

    public void createPetCellBao(Player player, int gender, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, true, false, false, false, (byte) gender);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (Exception e) {
            }
        }).start();
    }

    public void createPetBillNhi(Player player, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, false, true, false, false);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (InterruptedException ex) {
                System.out.println("Lỗi tại đây");
            }
        }).start();
    }

    public void createPetBillNhi(Player player, int gender, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, false, true, false, false, (byte) gender);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (Exception e) {
            }
        }).start();
    }

    public void createPetFideTrau(Player player, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, false, false, true, false);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (InterruptedException ex) {
                System.out.println("Lỗi tại đây");
            }
        }).start();
    }

    public void createPetFideTrau(Player player, int gender, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, false, false, true, false, (byte) gender);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (Exception e) {
            }
        }).start();
    }

    public void createPetSuperPicolo(Player player, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, false, false, false, true);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (InterruptedException ex) {
                System.out.println("Lỗi tại đây");
            }
        }).start();
    }

    public void createPetSuperPicolo(Player player, int gender, byte... limitPower) {
        new Thread(() -> {
            try {
                createNewPet(player, false, false, false, false, false, true, (byte) gender);
                if (limitPower != null && limitPower.length == 1) {
                    player.pet.nPoint.limitPower = limitPower[0];
                    player.pet.nPoint.initPowerLimit();
                }
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Xin hãy thu nhận làm đệ tử");
            } catch (Exception e) {
            }
        }).start();
    }

    public void changeNormalPet(Player player, int gender) {
        byte limitPower = player.pet.nPoint.limitPower;
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        MapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        createNormalPet(player, gender, limitPower);

    }

    public void changeNormalPet(Player player) {
        byte limitPower = player.pet.nPoint.limitPower;
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        MapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        createNormalPet(player, limitPower);
    }

    public void changeMabuPet(Player player) {
        byte limitPower = player.pet.nPoint.limitPower;
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        MapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        createMabuPet(player, limitPower);
    }

    public void changeMabuPet(Player player, int gender) {
        byte limitPower = player.pet.nPoint.limitPower;
        if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
            player.pet.unFusion();
        }
        MapService.gI().exitMap(player.pet);
        player.pet.dispose();
        player.pet = null;
        createMabuPet(player, gender, limitPower);
    }

    public void changeSuperPet(Player player, int gender, int typePet) {
        try {
            byte limitPower = player.pet.nPoint.limitPower;
            if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
                player.pet.unFusion();
            }
            MapService.gI().exitMap(player.pet);
            player.pet.dispose();
            player.pet = null;
            switch (typePet) {
                case 0:
                    createPetBulo(player, gender, limitPower);
                    break;
                case 1:
                    createPetCellBao(player, gender, limitPower);
                    break;
                case 2:
                    createPetBillNhi(player, gender, limitPower);
                    break;
                case 3:
                    createPetFideTrau(player, gender, limitPower);
                    break;
                case 4:
                    createPetSuperPicolo(player, gender, limitPower);
                    break;
                default:
                    // Xử lý trường hợp không hợp lệ
                    System.out.println("Loại Pet không hợp lệ");
                    break;
            }
        } catch (Exception e) {

        }
    }

    public void changeNamePet(Player player, String name) {
        if (!InventoryService.gI().existItemBag(player, 400)) {
            Service.getInstance().sendThongBao(player, "Bạn cần thẻ đặt tên đệ tử, mua tại Santa");
            return;
        } else if (Util.haveSpecialCharacter(name)) {
            Service.getInstance().sendThongBao(player, "Tên không được chứa ký tự đặc biệt");
            return;
        } else if (name.length() > 10) {
            Service.getInstance().sendThongBao(player, "Tên quá dài");
            return;
        }
        MapService.gI().exitMap(player.pet);
        player.pet.name = "$" + name.toLowerCase().trim();
        InventoryService.gI().subQuantityItemsBag(player, InventoryService.gI().findItemBagByTemp(player, 400), 1);
        new Thread(() -> {
            try {
                Thread.sleep(1000);
                Service.getInstance().chatJustForMe(player, player.pet, "Cảm ơn sư phụ đã đặt cho con tên " + name);
            } catch (Exception e) {
            }
        }).start();
    }

    private int[] getDataPetNormal() {
        int[] hpmp = { 1700, 1800, 1900, 2000, 2100, 2200 };
        int[] petData = new int[5];
        petData[0] = Util.nextInt(40, 105) * 20; // hp
        petData[1] = Util.nextInt(40, 105) * 20; // mp
        petData[2] = Util.nextInt(20, 45); // dame
        petData[3] = Util.nextInt(9, 50); // def
        petData[4] = Util.nextInt(0, 2); // crit
        return petData;
    }

    private int[] getDataPetMabu() {
        int[] hpmp = { 1700, 1800, 1900, 2000, 2100, 2200 };
        int[] petData = new int[5];
        petData[0] = Util.nextInt(40, 105) * 20; // hp
        petData[1] = Util.nextInt(40, 105) * 20; // mp
        petData[2] = Util.nextInt(50, 120); // dame
        petData[3] = Util.nextInt(9, 50); // def
        petData[4] = Util.nextInt(0, 2); // crit
        return petData;
    }

    private int[] getDataPetSuper() { // chỉnh chỉ số pet mới
        int[] hpmp = { 1700, 1800, 1900, 2000, 2100, 2200 };
        int[] petData = new int[5];
        petData[0] = Util.nextInt(40, 105) * 20; // hp
        petData[1] = Util.nextInt(40, 105) * 20; // mp
        petData[2] = Util.nextInt(50, 120); // dame
        petData[3] = Util.nextInt(9, 200); // def
        petData[4] = Util.nextInt(0, 2); // crit
        return petData;
    }

    public void createNewPet(Player player, boolean isMabu, boolean isBulo, boolean isCellBao, boolean isBillNhi,
            boolean isFideTrau, boolean isSuperPicolo, byte... gender) {
        int[] data = isMabu ? getDataPetMabu()
                : isBulo ? getDataPetSuper()
                        : isCellBao ? getDataPetSuper()
                                : isFideTrau ? getDataPetSuper()
                                        : isSuperPicolo ? getDataPetSuper()
                                                : isBillNhi ? getDataPetSuper() : getDataPetNormal();
        Pet pet = new Pet(player);
        pet.name = "$" + (isMabu ? "Mabư"
                : isBulo ? "Black Super Saiyan 5"
                        : isCellBao ? "Gogeta Ssj4"
                                : isBillNhi ? "Bill Nhí"
                                        : isFideTrau ? "Fide Trẩu" : isSuperPicolo ? "Super Picolo" : "Đệ tử");
        pet.gender = (gender != null && gender.length != 0) ? gender[0] : (byte) Util.nextInt(0, 2);
        pet.id = -player.id;
        pet.nPoint.power = isMabu ? 1500000
                : isBulo ? 1500000
                        : isCellBao ? 1500000
                                : isBillNhi ? 1500000 : isFideTrau ? 1500000 : isSuperPicolo ? 1500000 : 2000;
        pet.isMabu = isMabu;
        pet.isBulo = isBulo;
        pet.isCellBao = isCellBao;
        pet.isBillNhi = isBillNhi;
        pet.isFideTrau = isFideTrau;
        pet.isSuperPicolo = isSuperPicolo;
        pet.nPoint.stamina = 1000;
        pet.nPoint.maxStamina = 1000;
        pet.nPoint.hpg = data[0];
        pet.nPoint.mpg = data[1];
        pet.nPoint.dameg = data[2];
        pet.nPoint.defg = data[3];
        pet.nPoint.critg = data[4];
        for (int i = 0; i < 6; i++) {
            pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }
        pet.playerSkill.skills.add(SkillUtil.createSkill(Util.nextInt(0, 2) * 2, 1));
        for (int i = 0; i < 3; i++) {
            pet.playerSkill.skills.add(SkillUtil.createEmptySkill());
        }
        pet.nPoint.calPoint();
        pet.nPoint.setFullHpMp();
        player.pet = pet;
    }

    // --------------------------------------------------------------------------
    // Second-generation disciple (Uub / Kid Jiren / Kid Beer)

    public static final int KILIS_TARGET = 3000;

    public static int scaleGen2Stat(int base) {
        return (int) Math.min(Integer.MAX_VALUE, Math.round(base * 1.3D));
    }

    public static String getGen2Name(byte gender) {
        return switch (gender) {
            case ConstPlayer.TRAI_DAT -> "$Uub";
            case ConstPlayer.NAMEC -> "$Kid Jiren";
            default -> "$Kid Beer";
        };
    }

    public boolean isEligibleForDisciple2(Player player) {
        if (player == null || player.pet == null || player.pet.nPoint == null) {
            return false;
        }
        if (player.pet.nPoint.power < Pet.GEN2_EXCHANGE_POWER) {
            return false;
        }
        if (player.pet.isMabu) {
            return true;
        }
        return player.pet.isNormalPet()
                && player.mabuEgg != null
                && player.mabuEgg.getSecondDone() <= 0;
    }

    public boolean hasEquippedItems(Pet pet) {
        if (pet == null || pet.inventory == null || pet.inventory.itemsBody == null) {
            return false;
        }
        for (Item item : pet.inventory.itemsBody) {
            if (item != null && item.isNotNullItem()) {
                return true;
            }
        }
        return false;
    }

    public boolean isKilisBottle(Item item) {
        return item != null && item.isNotNullItem()
                && ItemIdAliases.sameLegacy(item.template.id, ConstItem.BINH_HUT_NANG_LUONG);
    }

    public int getBottleKilis(Item item) {
        if (!isKilisBottle(item) || item.itemOptions == null) {
            return 0;
        }
        for (ItemOption io : item.itemOptions) {
            if (io != null && io.optionTemplate != null
                    && io.optionTemplate.id == ConstItem.OPTION_KILIS) {
                return Math.max(0, io.param);
            }
        }
        return 0;
    }

    public Item findKilisBottle(Player player, boolean onlyUnfinished) {
        if (player == null || player.inventory == null || player.inventory.itemsBag == null) {
            return null;
        }
        for (Item item : player.inventory.itemsBag) {
            if (isKilisBottle(item) && item.quantity > 0) {
                if (!onlyUnfinished || getBottleKilis(item) < KILIS_TARGET) {
                    return item;
                }
            }
        }
        return null;
    }

    public Item createKilisBottle() {
        Item bottle = ItemService.gI().createNewItem((short) ConstItem.BINH_HUT_NANG_LUONG, 1);
        bottle.itemOptions.add(new ItemOption(ConstItem.OPTION_KILIS, 0));
        bottle.itemOptions.add(new ItemOption(30, 0));
        return bottle;
    }

    public int tryAbsorbKilisOnKill(Player attacker, nro.models.mob.Mob mob) {
        nro.server.GameConfig cfg = nro.server.Manager.gI().getGameConfig();
        int num = cfg != null ? cfg.getKilisAbsorbNumerator() : 1;
        int den = cfg != null ? cfg.getKilisAbsorbDenominator() : 100;
        return tryAbsorbKilisOnKill(attacker, mob, num, den, System.currentTimeMillis());
    }

    public int tryAbsorbKilisOnKill(Player attacker, nro.models.mob.Mob mob, int numerator, int denominator, long now) {
        if (attacker == null || mob == null || mob.tempId != nro.consts.ConstMob.CADIC_M
                || mob.zone == null || mob.zone.map == null
                || mob.zone.map.mapId != nro.consts.ConstMap.SA_MAC_HOANG_VU
                || numerator <= 0 || denominator <= 0) {
            return 0;
        }
        Player owner = attacker.isPet ? ((Pet) attacker).master : attacker;
        if (owner == null || owner.isBoss || owner.isMiniPet) {
            return 0;
        }
        synchronized (owner) {
            if (owner.isDie() || owner.beforeDispose || owner.isDisposed()
                    || owner.zone == null || owner.zone.map == null
                    || owner.zone.map.mapId != nro.consts.ConstMap.SA_MAC_HOANG_VU
                    || owner.itemTime == null || !owner.itemTime.hasActiveTDLT(now)) {
                return 0;
            }
            Item bottle = findKilisBottle(owner, true);
            if (bottle == null) {
                return 0;
            }
            int current = getBottleKilis(bottle);
            if (current >= KILIS_TARGET) {
                return 0;
            }
            // Kilis charm doubles absorption probability only, never Kilis gained per roll (+1).
            int effectiveNum = owner.itemTime.hasActiveKilisBoost(now)
                    ? (int) Math.min((long) denominator, (long) numerator * 2L)
                    : Math.min(denominator, numerator);
            if (effectiveNum <= 0 || !Util.isTrue(effectiveNum, denominator)) {
                return 0;
            }
            int updated = Math.min(KILIS_TARGET, current + 1);
            ItemOption kilisOpt = null;
            for (ItemOption io : bottle.itemOptions) {
                if (io != null && io.optionTemplate != null
                        && io.optionTemplate.id == ConstItem.OPTION_KILIS) {
                    kilisOpt = io;
                    break;
                }
            }
            if (kilisOpt == null) {
                bottle.itemOptions.add(new ItemOption(ConstItem.OPTION_KILIS, updated));
            } else {
                kilisOpt.param = updated;
            }
            InventoryService.gI().sendItemBags(owner);
            if (updated >= KILIS_TARGET) {
                Service.getInstance().sendThongBao(owner,
                        "Bình hút năng lượng đã đạt " + KILIS_TARGET + "/" + KILIS_TARGET
                                + " Kilis! Hãy tháo hết trang bị đệ tử và dùng bình để đổi đệ mới");
            } else {
                Service.getInstance().sendThongBao(owner,
                        "Hút được +1 Kilis (" + updated + "/" + KILIS_TARGET + ")");
            }
            return 1;
        }
    }

    public boolean exchangeToGen2Pet(Player player, Item bottle) {
        return exchangeToGen2Pet(player, bottle, (byte) Util.nextInt(0, 2));
    }

    public boolean exchangeToGen2Pet(Player player, Item bottle, byte newGender) {
        if (player == null || player.inventory == null) {
            return false;
        }
        synchronized (player) {
            if (player.isDie() || player.isUseMaBaoVe || player.beforeDispose || player.isDisposed()) {
                return false;
            }
            if (!isKilisBottle(bottle) || bottle.quantity <= 0 || !player.inventory.itemsBag.contains(bottle)) {
                return false;
            }
            int kilis = getBottleKilis(bottle);
            if (kilis < KILIS_TARGET) {
                Service.getInstance().sendThongBao(player,
                        "Bình hút năng lượng chưa đầy (" + kilis + "/" + KILIS_TARGET + " Kilis)");
                return false;
            }
            if (!isEligibleForDisciple2(player)) {
                Service.getInstance().sendThongBao(player,
                        "Cần đệ tử Mabư đạt từ 40 tỷ sức mạnh, hoặc đệ thường đạt 40 tỷ kèm trứng Mabư đã hết thời gian ấp");
                return false;
            }
            if (hasEquippedItems(player.pet)) {
                Service.getInstance().sendThongBao(player,
                        "Vui lòng tháo toàn bộ trang bị trên người đệ tử trước khi đổi");
                return false;
            }
            if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
                player.pet.unFusion();
            }
            Pet oldPet = player.pet;
            Pet newPet = buildGen2Pet(player, oldPet, normalizeGender(newGender), true);
            replacePetAtomically(player, oldPet, newPet, bottle);
            return true;
        }
    }

    public boolean rerollGen2Pet(Player player, Item item) {
        return rerollGen2Pet(player, item, (byte) Util.nextInt(0, 2));
    }

    public boolean rerollGen2Pet(Player player, Item item, byte newGender) {
        if (player == null || player.inventory == null) {
            return false;
        }
        synchronized (player) {
            if (player.isDie() || player.isUseMaBaoVe || player.beforeDispose || player.isDisposed()) {
                return false;
            }
            if (item == null || !item.isNotNullItem() || item.quantity <= 0
                    || !ItemIdAliases.sameLegacy(item.template.id, ConstItem.DOI_DE_TU_2)
                    || !player.inventory.itemsBag.contains(item)) {
                return false;
            }
            if (player.pet == null || !player.pet.isGen2) {
                Service.getInstance().sendThongBao(player,
                        "Chỉ áp dụng cho đệ tử thế hệ mới (Uub, Kid Jiren, Kid Beer)");
                return false;
            }
            if (hasEquippedItems(player.pet)) {
                Service.getInstance().sendThongBao(player,
                        "Vui lòng tháo toàn bộ trang bị trên người đệ tử trước khi đổi");
                return false;
            }
            if (player.fusion.typeFusion != ConstPlayer.NON_FUSION) {
                player.pet.unFusion();
            }
            Pet oldPet = player.pet;
            Pet newPet = buildGen2Pet(player, oldPet, normalizeGender(newGender), false);
            replacePetAtomically(player, oldPet, newPet, item);
            return true;
        }
    }

    private byte normalizeGender(byte gender) {
        if (gender < ConstPlayer.TRAI_DAT || gender > ConstPlayer.XAYDA) {
            return (byte) Util.nextInt(0, 2);
        }
        return gender;
    }

    private Pet buildGen2Pet(Player player, Pet oldPet, byte newGender, boolean applyGen2Multiplier) {
        Pet pet = new Pet(player);
        pet.id = -player.id;
        pet.gender = newGender;
        pet.isGen2 = true;
        pet.name = getGen2Name(newGender);
        pet.status = oldPet.status == Pet.FUSION ? Pet.PROTECT : oldPet.status;
        pet.nPoint.power = Pet.GEN2_EXCHANGE_POWER;
        pet.nPoint.tiemNang = oldPet.nPoint.tiemNang;
        pet.nPoint.limitPower = oldPet.nPoint.limitPower;
        pet.nPoint.initPowerLimit();
        pet.nPoint.stamina = oldPet.nPoint.stamina > 0 ? oldPet.nPoint.stamina : 1000;
        pet.nPoint.maxStamina = oldPet.nPoint.maxStamina > 0 ? oldPet.nPoint.maxStamina : 1000;
        if (applyGen2Multiplier) {
            pet.nPoint.hpg = scaleGen2Stat(oldPet.nPoint.hpg);
            pet.nPoint.mpg = scaleGen2Stat(oldPet.nPoint.mpg);
            pet.nPoint.dameg = scaleGen2Stat(oldPet.nPoint.dameg);
            pet.nPoint.defg = scaleGen2Stat(oldPet.nPoint.defg);
            pet.nPoint.critg = scaleGen2Stat(oldPet.nPoint.critg);
        } else {
            pet.nPoint.hpg = oldPet.nPoint.hpg;
            pet.nPoint.mpg = oldPet.nPoint.mpg;
            pet.nPoint.dameg = oldPet.nPoint.dameg;
            pet.nPoint.defg = oldPet.nPoint.defg;
            pet.nPoint.critg = oldPet.nPoint.critg;
        }
        for (int i = 0; i < Pet.GEN2_BODY_SLOTS; i++) {
            pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
        }
        pet.playerSkill.skills.add(SkillUtil.createSkill(Util.nextInt(0, 2) * 2, 1));
        for (int i = 0; i < 4; i++) {
            pet.playerSkill.skills.add(SkillUtil.createEmptySkill());
        }
        // Power is 40 billion: unlock skills 2-4 at level 1 immediately; slot 5 stays locked until 60B.
        pet.openSkill2();
        pet.openSkill3();
        pet.openSkill4();
        pet.nPoint.calPoint();
        pet.nPoint.setFullHpMp();
        return pet;
    }

    private void replacePetAtomically(Player player, Pet oldPet, Pet newPet, Item consumedItem) {
        if (oldPet.zone != null) {
            MapService.gI().exitMap(oldPet);
        }
        oldPet.dispose();
        player.pet = newPet;
        InventoryService.gI().subQuantityItemsBag(player, consumedItem, 1);
        InventoryService.gI().sendItemBags(player);
        newPet.joinMapMaster();
        Service.getInstance().point(player);
        Service.getInstance().showInfoPet(player);
        Service.getInstance().Send_Caitrang(newPet);
        Service.getInstance().sendFlagBag(newPet);
        Service.getInstance().sendThongBao(player,
                "Chúc mừng bạn đã nhận được đệ tử " + newPet.name.substring(1));
    }

    // --------------------------------------------------------------------------
}
