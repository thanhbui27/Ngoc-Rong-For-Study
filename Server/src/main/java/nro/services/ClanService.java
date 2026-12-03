package nro.services;

import nro.consts.Cmd;
import nro.consts.ConstAchive;
import nro.consts.ConstNpc;
import nro.jdbc.DBService;
import nro.models.item.FlagBag;
import nro.models.Part;
import nro.models.PartManager;
import nro.models.clan.Clan;
import nro.models.clan.ClanMember;
import nro.models.clan.ClanMessage;
import nro.models.item.Item;
import nro.models.player.Player;
import nro.server.Client;
import nro.server.Manager;
import nro.server.io.Message;
import nro.utils.Log;
import nro.utils.Util;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.List;
import nro.services.func.ChangeMapService;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 *
 *
 */
public class ClanService {

    // get clan
    private static final byte REQUEST_FLAGS_CHOOSE_CREATE_CLAN = 1;
    private static final byte ACCEPT_CREATE_CLAN = 2;
    private static final byte REQUEST_FLAGS_CHOOSE_CHANGE_CLAN = 3;
    private static final byte ACCEPT_CHANGE_INFO_CLAN = 4;

    // clan message
    private static final byte CHAT = 0;
    private static final byte ASK_FOR_PEA = 1;
    private static final byte ASK_FOR_JOIN_CLAN = 2;

    // join clan
    private static final byte ACCEPT_ASK_JOIN_CLAN = 0;
    private static final byte CANCEL_ASK_JOIN_CLAN = 1;

    // clan remote
    private static final byte KICK_OUT = -1;
    private static final byte CAT_CHUC = 2;
    private static final byte PHONG_PHO = 1;
    private static final byte PHONG_PC = 0;

    // clan invite
    private static final byte SEND_INVITE_CLAN = 0;
    private static final byte ACCEPT_JOIN_CLAN = 1;

    private static ClanService i;

    ClanService() {
    }

    public static ClanService gI() {
        if (i == null) {
            i = new ClanService();
        }
        return i;
    }

    public Clan getClanById(int id) throws Exception {
        for (Clan clan : Manager.CLANS) if (clan != null && clan.id == id && clan.name != null) return clan;
        return null;
    }

    private boolean inClanDungeon(Player player) {
        if (player == null || player.zone == null) return false;
        int id = player.zone.map.mapId;
        return player.zone instanceof nro.models.map.dungeon.zones.ZDungeon
                || MapService.gI().isMapDoanhTrai(id) || MapService.gI().isMapBanDoKhoBau(id)
                || MapService.gI().isMapKhiGas(id) || id == 153;
    }

    private boolean canChangeClan(Player player) {
        if (player == null || player.beforeDispose || player.isDisposed()) return false;
        if (inClanDungeon(player)) {
            Service.gI().sendThongBao(player, "Hãy ra khỏi phó bản hoặc khu bang hội trước khi đổi bang");
            return false;
        }
        return true;
    }

    public static boolean isNullClan(int clanid) {
        return Manager.CLANS.get(clanid) == null;
    }

    public List<Clan> getClans(String name) {
        List<Clan> listClan = new ArrayList();
        if (Manager.CLANS.size() <= 20) {
            for (Clan clan : Manager.CLANS) {
                if (clan.name.contains(name)) {
                    listClan.add(clan);
                }
            }
        } else {
            int n = Util.nextInt(0, Manager.CLANS.size() - 20);
            for (int i = n; i < Manager.CLANS.size(); i++) {
                Clan clan = Manager.CLANS.get(i);
                if (clan.name.contains(name)) {
                    listClan.add(clan);
                }
                if (listClan.size() >= 20) {
                    break;
                }
            }
        }

        // for (Clan clan : Manager.CLANS) {
        // if (clan.name.contains(name)) {
        // listClan.add(clan);
        // }
        // if (listClan.size() >= 20) {
        // break;
        // }
        // }
        return listClan;
    }

    public void getClan(Player player, Message msg) {
        try {
            byte action = msg.reader().readByte();
            switch (action) {
                case REQUEST_FLAGS_CHOOSE_CREATE_CLAN:
                    FlagBagService.gI().sendListFlagClan(player);
                    break;
                case ACCEPT_CREATE_CLAN:
                    byte imgId = msg.reader().readByte();
                    String name = msg.reader().readUTF();
                    createClan(player, imgId, name);
                    break;
                case REQUEST_FLAGS_CHOOSE_CHANGE_CLAN:
                    FlagBagService.gI().sendListFlagClan(player);
                    break;
                case ACCEPT_CHANGE_INFO_CLAN:
                    imgId = msg.reader().readByte();
                    String slogan = msg.reader().readUTF();
                    changeInfoClan(player, imgId, slogan);
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();

        }
    }

    public void clanMessage(Player player, Message msg) {
        try {
            byte type = msg.reader().readByte();
            switch (type) {
                case CHAT:
                    chat(player, msg.reader().readUTF());
                    break;
                case ASK_FOR_PEA:
                    askForPea(player);
                    break;
                case ASK_FOR_JOIN_CLAN:
                    askForJoinClan(player, msg.reader().readInt());
                    break;
            }
        } catch (Exception e) {
        }

    }

    // cho đậu
    public void clanDonate(Player giver, Message msg) {
        try {
            Clan clan = giver.clan;
            if (clan == null) return;
            int messageId = msg.reader().readInt();
            ClanMessage request = clan.getClanMessage(messageId);
            Player receiver = request == null ? null : clan.getPlayerOnline(request.playerId);
            if (receiver == null || receiver == giver) return;
            Player first = giver.id < receiver.id ? giver : receiver;
            Player second = first == giver ? receiver : giver;
            synchronized (first) {
                synchronized (second) {
                    synchronized (clan) {
                        if (giver.clan != clan || receiver.clan != clan || giver.beforeDispose || receiver.beforeDispose
                                || giver.isDisposed() || receiver.isDisposed() || giver.isUseMaBaoVe || receiver.isUseMaBaoVe
                                || clan.getClanMember((int) giver.id) == null || clan.getClanMember((int) receiver.id) == null
                                || request != clan.getClanMessage(messageId) || request.type != 1
                                || request.playerId != receiver.id || request.receiveDonate >= request.maxDonate
                                || request.maxDonate <= 0) return;
                        Item pea = InventoryService.gI().getPeaBox(giver);
                        if (pea == null || pea.quantity <= 0) return;
                        Item copy = ItemService.gI().copyItem(pea);
                        copy.quantity = 1;
                        if (!InventoryService.gI().addItemBag(receiver, copy, 0)) {
                            Service.gI().sendThongBao(giver, "Hành trang người nhận không còn chỗ trống");
                            return;
                        }
                        InventoryService.gI().subQuantityItem(giver.inventory.itemsBox, pea, 1);
                        request.receiveDonate++;
                    }
                    giver.playerTask.addAchievementProgress(ConstAchive.HO_TRO_DONG_DOI, 1);
                    InventoryService.gI().sendItemBags(receiver);
                    InventoryService.gI().sendItemBox(giver);
                    Service.gI().sendThongBao(receiver, giver.name + " đã cho bạn đậu thần");
                    clan.sendMessageClan(request);
                }
            }
        } catch (java.io.IOException e) {
            Log.error(ClanService.class, e);
        }
    }

    public void joinClan(Player player, Message msg) {
        try {
            int clanMessageId = msg.reader().readInt();
            byte action = msg.reader().readByte();
            switch (action) {
                case ACCEPT_ASK_JOIN_CLAN:
                    acceptAskJoinClan(player, clanMessageId);
                    break;
                case CANCEL_ASK_JOIN_CLAN:
                    cancelAskJoinClan(player, clanMessageId);
                    break;
            }
        } catch (Exception e) {
        }

    }

    public void clanRemote(Player player, Message msg) {
        try {
            int playerId = msg.reader().readInt();
            byte role = msg.reader().readByte();
            switch (role) {
                case CAT_CHUC:
                    catChuc(player, playerId);
                    break;
                case KICK_OUT:
                    kickOut(player, playerId);
                    break;
                case PHONG_PHO:
                    phongPho(player, playerId);
                    break;
                case PHONG_PC:
                    showMenuNhuongPc(player, playerId);
                    break;
            }

        } catch (Exception e) {
        }
    }

    public void clanInvite(Player player, Message msg) {
        try {
            byte action = msg.reader().readByte();
            switch (action) {
                case SEND_INVITE_CLAN:
                    sendInviteClan(player, msg.reader().readInt());
                    break;
                case ACCEPT_JOIN_CLAN:
                    acceptJoinClan(player, msg.reader().readInt());
                    break;
            }
        } catch (Exception e) {
        }

    }

    // --------------------------------------------------------------------------
    /**
     * Mời vào bang
     */
    private void sendInviteClan(Player player, int playerId) {
        Player invited = Client.gI().getPlayer(playerId);
        Clan clan = player.clan;
        if (invited == null || invited == player || clan == null) return;
        synchronized (invited) {
            synchronized (clan) {
                if (player.clan != clan || !(clan.isLeader(player) || clan.isDeputy(player))
                        || invited.clan != null || !canChangeClan(invited) || clan.getCurrMembers() >= clan.maxMember) return;
                invited.pendingClanInvite = clan;
                invited.clanInviteExpiresAt = System.currentTimeMillis() + 60_000;
            }
            try {
                Message msg = new Message(-57);
                msg.writer().writeUTF(player.name + " mời bạn vào bang " + clan.name);
                msg.writer().writeInt(clan.id);
                msg.writer().writeInt(758435);
                invited.sendMessage(msg);
                msg.cleanup();
            } catch (java.io.IOException e) { Log.error(ClanService.class, e); }
        }
    }

    /**
     * Đồng ý mời vào bang
     */
    private void acceptJoinClan(Player player, int clanId) {
        Clan joined = null;
        synchronized (player) {
            Clan clan = player.pendingClanInvite;
            if (clan == null || clan.id != clanId || System.currentTimeMillis() >= player.clanInviteExpiresAt) return;
            synchronized (clan) {
                if (player.clan != null || !canChangeClan(player) || clan.name == null
                        || clan.getCurrMembers() >= clan.maxMember || player.playerTask.taskMain == null
                        || player.playerTask.taskMain.id < 10) return;
                player.pendingClanInvite = null;
                player.clan = clan;
                clan.addClanMember(player, Clan.MEMBER);
                clan.addMemberOnline(player);
                joined = clan;
            }
        }
        notifyJoined(player, joined);
    }

    private void notifyJoined(Player player, Clan clan) {
        clan.sendMyClanForAllMember();
        sendClanId(player);
        Service.gI().sendFlagBag(player);
        ItemTimeService.gI().sendTextDoanhTrai(player);
        checkDoneTaskJoinClan(clan);
    }

    /**
     * Chấp nhận xin vào bang
     */
    private void acceptAskJoinClan(Player player, int clanMessageId) {
        Clan clan = player.clan;
        if (clan == null) return;
        ClanMessage request = clan.getClanMessage(clanMessageId);
        Player applicant = request == null ? null : Client.gI().getPlayer(request.playerId);
        if (applicant == null) return;
        synchronized (applicant) {
            synchronized (clan) {
                if (player.clan != clan || !clan.isLeader(player) || request.type != 2 || request.role != -1
                        || applicant.id != request.playerId || applicant.clan != null || !canChangeClan(applicant)
                        || clan.getClanMember((int) applicant.id) != null || clan.getCurrMembers() >= clan.maxMember
                        || applicant.playerTask.taskMain == null || applicant.playerTask.taskMain.id < 10) return;
                applicant.clan = clan;
                clan.addClanMember(applicant, Clan.MEMBER);
                clan.addMemberOnline(applicant);
                request.type = 0;
                request.role = Clan.LEADER;
                request.playerId = (int) player.id;
                request.playerName = player.name;
                request.text = "Chấp nhận " + applicant.name + " vào bang.";
                request.color = ClanMessage.RED;
            }
        }
        notifyJoined(applicant, clan);
    }

    /**
     * Từ chối xin vào bang
     */
    private void cancelAskJoinClan(Player player, int clanMessageId) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (clan) {
            if (player.clan != clan) return;

            if (clan != null && clan.isLeader(player)) {
                ClanMessage cmg = clan.getClanMessage(clanMessageId);
                if (cmg != null && cmg.type == 2 && cmg.role == -1) {
                    Player newMember = Client.gI().getPlayer(cmg.playerId);
                    cmg.type = 0;
                    cmg.role = Clan.LEADER;
                    cmg.playerId = (int) player.id;
                    cmg.playerName = player.name;
                    cmg.isNewMessage = 0;
                    cmg.color = ClanMessage.RED;
                    cmg.text = "Từ chối " + cmg.playerName + " vào bang";
                    if (newMember != null) {
                        Service.getInstance().sendThongBao(newMember, "Bang hội " + clan.name + " đã từ chối bạn vào bang");
                    }
                    clan.sendMyClanForAllMember();
                }
            }

        }
    }

    /**
     * Xin đậu
     */
    private void askForPea(Player player) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (clan) {
            if (player.clan != clan) return;

            if (clan != null) {
                ClanMember cm = clan.getClanMember((int) player.id);
                if (cm != null) {
                    if ((cm.timeAskPea + 1000 * 60 * 5) < System.currentTimeMillis()) {
                        cm.timeAskPea = System.currentTimeMillis();
                        ClanMessage cmg = new ClanMessage(clan);
                        cmg.type = 1;
                        cmg.playerId = cm.id;
                        cmg.playerName = cm.name;
                        cmg.role = cm.role;
                        cmg.receiveDonate = 0;
                        cmg.maxDonate = 5;
                        clan.addClanMessage(cmg);
                        clan.sendMessageClan(cmg);
                    } else {
                        Service.getInstance().sendThongBao(player, "Bạn chỉ có thể xin đậu 5 phút 1 lần.");
                    }
                }
            }

        }
    }

    /**
     * Xin vào bang
     */
    private void askForJoinClan(Player player, int clanId) {
        synchronized (player) {
            if (!canChangeClan(player)) return;
            try {
                if (player.clan == null) {
                    Clan clan = getClanById(clanId);
                    if (clan != null) {
                        boolean isMeInClan = false;
                        for (ClanMember cm : clan.members) {
                            if (cm.id == player.id) {
                                isMeInClan = true;
                                break;
                            }
                        }
                        if (!isMeInClan) {
                            if (clan.getCurrMembers() < clan.maxMember) {
                                boolean asked = false;
                                for (ClanMessage c : clan.getCurrClanMessages()) {
                                    if (c.type == 2 && c.playerId == (int) player.id
                                            && c.role == -1) {
                                        asked = true;
                                        break;
                                    }
                                }
                                if (!asked) {
                                    ClanMessage cmg = new ClanMessage(clan);
                                    cmg.type = 2;
                                    cmg.playerId = (int) player.id;
                                    cmg.playerName = player.name;
                                    cmg.playerPower = player.nPoint.power;
                                    cmg.role = -1;
                                    clan.addClanMessage(cmg);
                                    clan.sendMessageClan(cmg);
                                }
                            } else {
                                Service.getInstance().sendThongBao(player, "Bang hội đã đủ người");
                            }
                        } else {
                            Service.getInstance().sendThongBao(player, "Không thể thực hiện");
                        }
                    }
                } else {
                    Service.getInstance().sendThongBao(player, "Không thể thực hiện");
                }
            } catch (Exception ex) {
                Service.getInstance().sendThongBao(player, ex.getMessage());
            }

        }
    }

    /**
     * Đổi thông tin clan (cờ, khẩu hiệu)
     */
    private void changeInfoClan(Player player, byte imgId, String slogan) {
        if (!slogan.equals("")) {
            changeSlogan(player, slogan);
        } else {
            changeFlag(player, imgId);
        }
    }

    /**
     * Tạo clan mới
     */
    private void createClan(Player player, byte imgId, String name) {
        synchronized (player) {
            if (!canChangeClan(player) || player.clan != null) return;
            if (name.length() > 30) {
                Service.gI().sendThongBao(player, "Tên bang hội không được quá 30 ký tự");
                return;
            }
            FlagBag flag = FlagBagService.gI().getFlagBag(imgId);
            if (flag == null) return;
            if (player.inventory.gold < flag.gold || player.inventory.getGem() < flag.gem) {
                Service.gI().sendThongBao(player, "Bạn không đủ vàng hoặc ngọc");
                return;
            }
            Clan clan = new Clan();
            clan.imgId = imgId;
            clan.name = name;
            clan.addClanMember(player, Clan.LEADER);
            if (!clan.insert()) {
                player.clanMember = null;
                Service.gI().sendThongBao(player, "Chưa thể lưu bang hội, chưa thu phí tạo bang");
                return;
            }
            player.inventory.gold -= Math.max(0, flag.gold);
            if (flag.gem > 0) player.inventory.subGem(flag.gem);
            player.clan = clan;
            Manager.addClan(clan);
            clan.addMemberOnline(player);
            PlayerService.gI().sendInfoHpMpMoney(player);
            Service.gI().sendFlagBag(player);
            sendMyClan(player);
            TaskService.gI().checkDoneTaskJoinClan(player);
        }
    }

    // danh sách clan
    public void sendListClan(Player player, String name) {
        Message msg;
        try {
            List<Clan> clans = getClans(name);
            msg = new Message(-47);
            msg.writer().writeByte(clans.size());
            for (Clan clan : clans) {
                msg.writer().writeInt(clan.id);
                msg.writer().writeUTF(clan.name);
                msg.writer().writeUTF(clan.slogan);
                msg.writer().writeByte(clan.imgId);
                msg.writer().writeUTF(String.valueOf(clan.powerPoint));
                msg.writer().writeUTF(clan.getLeader().name);
                msg.writer().writeByte(clan.getCurrMembers());
                msg.writer().writeByte(clan.maxMember);
                msg.writer().writeInt(clan.createTime);
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {

        }
    }

    public void sendListMemberClan(Player player, int clanId) {
        try {
            Clan clan = getClanById(clanId);
            if (clan != null) {
                clan.reloadClanMember();
                Message msg;
                try {
                    msg = new Message(Cmd.CLAN_MEMBER);
                    msg.writer().writeByte(clan.getCurrMembers());
                    for (ClanMember cm : clan.getMembers()) {
                        msg.writer().writeInt((int) cm.id);
                        msg.writer().writeShort(cm.head);
                        if (player.isVersionAbove(220)) {
                            Part part = PartManager.getInstance().find(cm.head);
                            msg.writer().writeShort(part.getIcon(0));
                        }
                        msg.writer().writeShort(cm.leg);
                        msg.writer().writeShort(cm.body);
                        msg.writer().writeUTF(cm.name);
                        msg.writer().writeByte(cm.role);
                        msg.writer().writeUTF(Util.numberToMoney(cm.powerPoint));
                        msg.writer().writeInt(cm.donate);
                        msg.writer().writeInt(cm.receiveDonate);
                        msg.writer().writeInt(cm.clanPoint);
                        msg.writer().writeInt(cm.joinTime);
                    }
                    player.sendMessage(msg);
                    msg.cleanup();
                } catch (Exception e) {
                    Service.getInstance().sendThongBao(player, e.getMessage());
                }
            }
        } catch (Exception ex) {
            Service.getInstance().sendThongBao(player, ex.getMessage());

        }
    }

    public void sendRemoveClan(Player player) {
        Message msg;
        try {
            player.clan = null;
            player.clanMember = null;
            ClanService.gI().sendMyClan(player);
            ClanService.gI().sendClanId(player);
            Service.getInstance().sendFlagBag(player);
            Service.getInstance().sendThongBao(player, "Bạn đã giải tán bang thành công");
            ItemTimeService.gI().removeTextDoanhTrai(player);

            msg = new Message(Cmd.CLAN_INFO);
            msg.writer().writeInt(-1);
        } catch (Exception e) {
            Log.error(ClanService.class, e, "Lỗi send my clan " + player.clan.name + " - " + player.clan.id);
        }
    }

    public void sendMyClan(Player player) {
        Message msg = new Message(Cmd.CLAN_INFO);
        Clan clan = player.clan;
        try {
            if (clan == null) {
                msg.writer().writeInt(-1);
            } else {
                msg.writer().writeInt(clan.id);
                msg.writer().writeUTF(clan.name);
                msg.writer().writeUTF(clan.slogan);
                msg.writer().writeByte(clan.imgId);
                msg.writer().writeUTF(String.valueOf(clan.powerPoint));
                msg.writer().writeUTF(clan.getLeader().name);
                msg.writer().writeByte(clan.getCurrMembers());
                msg.writer().writeByte(clan.maxMember);
                msg.writer().writeByte(clan.getRole(player));
                msg.writer().writeInt(clan.clanPoint);
                msg.writer().writeByte(clan.level);
                for (ClanMember cm : clan.getMembers()) {
                    msg.writer().writeInt(cm.id);
                    msg.writer().writeShort(cm.head);
                    if (player.isVersionAbove(220)) {
                        Part part = PartManager.getInstance().find(cm.head);
                        msg.writer().writeShort(part.getIcon(0));
                    }
                    msg.writer().writeShort(cm.leg);
                    msg.writer().writeShort(cm.body);
                    msg.writer().writeUTF(cm.name);
                    msg.writer().writeByte(cm.role);
                    msg.writer().writeUTF(Util.numberToMoney(cm.powerPoint));
                    msg.writer().writeInt(cm.donate);
                    msg.writer().writeInt(cm.receiveDonate);
                    msg.writer().writeInt(cm.clanPoint);
                    msg.writer().writeInt(cm.memberPoint);
                    msg.writer().writeInt(cm.joinTime);
                }
                List<ClanMessage> clanMessages = clan.getCurrClanMessages();
                msg.writer().writeByte(clanMessages.size());
                for (ClanMessage cmg : clanMessages) {
                    msg.writer().writeByte(cmg.type);
                    msg.writer().writeInt(cmg.id);
                    msg.writer().writeInt(cmg.playerId);
                    if (cmg.type == 2) {
                        msg.writer().writeUTF(cmg.playerName + " (" + Util.numberToMoney(cmg.playerPower) + ")");
                    } else {
                        msg.writer().writeUTF(cmg.playerName);
                    }
                    msg.writer().writeByte(cmg.role);
                    msg.writer().writeInt(cmg.time);
                    if (cmg.type == 0) {
                        msg.writer().writeUTF(cmg.text);
                        msg.writer().writeByte(cmg.color);
                    } else if (cmg.type == 1) {
                        msg.writer().writeByte(cmg.receiveDonate);
                        msg.writer().writeByte(cmg.maxDonate);
                        msg.writer().writeByte(cmg.isNewMessage);
                    }
                }
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Log.error(ClanService.class, e, "Lỗi send my clan " + clan.name + " - " + clan.id);
        }
    }

    public void sendClanId(Player player) {
        Message msg;
        try {
            msg = new Message(-61);
            msg.writer().writeInt((int) player.id);
            if (player.clan == null) {
                msg.writer().writeInt(-1);
            } else {
                msg.writer().writeInt(player.clan.id);
            }
            Service.getInstance().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void showMenuLeaveClan(Player player) {
        NpcService.gI().createMenuConMeo(player, ConstNpc.CONFIRM_LEAVE_CLAN,
                -1, "Bạn có chắc chắn rời bang hội không?", "Đồng ý", "Từ chối");

    }

    public void showMenuNhuongPc(Player player, int playerId) {
        if (player.clan != null && player.clan.isLeader(player)) {
            ClanMember cm = player.clan.getClanMember(playerId);
            if (cm != null) {
                NpcService.gI().createMenuConMeo(player, ConstNpc.CONFIRM_NHUONG_PC, -1,
                        "Bạn có đồng ý nhường chức bang chủ cho " + cm.name + "?", new String[] { "Đồng ý", "Từ chối" },
                        playerId);
            }
        }
    }

    public void changeSlogan(Player player, String slogan) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (clan) {
            if (player.clan != clan) return;
            if (slogan.length() > 250) {
                slogan = slogan.substring(0, 250);
            }

            if (clan != null && clan.isLeader(player)) {
                clan.slogan = slogan;
                clan.sendMyClanForAllMember();
            }

        }
    }

    public void changeFlag(Player player, int imgId) {
        synchronized (player) {
            Clan clan = player.clan;
            if (clan == null) return;
            synchronized (clan) {

                if (clan != null && clan.isLeader(player) && imgId != clan.imgId) {
                    // sub money
                    FlagBag flagBag = FlagBagService.gI().getFlagBag(imgId);

                    if (flagBag != null) {
                        if (player.inventory.gold < flagBag.gold || player.inventory.getGem() < flagBag.gem) {
                            Service.gI().sendThongBao(player, "Bạn không đủ vàng hoặc ngọc");
                            return;
                        }
                        if (flagBag.gold > 0) {
                            if (player.inventory.gold >= flagBag.gold) {
                                player.inventory.gold -= flagBag.gold;
                            } else {
                                Service.getInstance().sendThongBao(player, "Bạn không đủ vàng, còn thiếu "
                                        + Util.numberToMoney(flagBag.gold - player.inventory.gold) + " vàng");
                                return;
                            }
                        }
                        if (flagBag.gem > 0) {
                            if (player.inventory.getGem() >= flagBag.gem) {
                                player.inventory.subGem(flagBag.gem);
                            } else {
                                Service.getInstance().sendThongBao(player, "Bạn không đủ ngọc, còn thiếu "
                                        + (flagBag.gem - player.inventory.getGem()) + " ngọc");
                                return;
                            }
                        }
                        PlayerService.gI().sendInfoHpMpMoney(player);
                        player.clan.imgId = imgId;
                        // ClanDAO.saveClan(player.clan);
                        clan.sendFlagBagForAllMember();

                    }
                }

            }
        }
    }

    // Rời khỏi bang
    public void RemoveClanAll(Player player) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (clan) {
            if (player.clan != clan || !clan.isLeader(player)) return;
            for (Player member : clan.membersInGame) if (!canChangeClan(member)) return;
            if (!removeClan(clan.id)) {
                Service.gI().sendThongBao(player, "Chưa thể lưu thay đổi bang hội, vui lòng thử lại");
                return;
            }
            List<Player> online = new java.util.ArrayList<>(clan.membersInGame);
            for (Player member : online) {
                member.clan = null;
                member.clanMember = null;
            }
            for (ClanMember member : clan.members) member.clan = null;
            clan.members.clear();
            clan.membersInGame.clear();
            clan.name = null;
            clan.slogan = null;
            Manager.CLANS.remove(clan);
            for (Player member : online) {
                try {
                    sendMyClan(member);
                    sendClanId(member);
                    Service.gI().sendFlagBag(member);
                    ItemTimeService.gI().removeTextDoanhTrai(member);
                    Service.gI().sendThongBao(member, "Bang hội đã được giải tán");
                } catch (RuntimeException e) { Log.error(ClanService.class, e); }
            }
        }
    }

    // Rời khỏi bang
    public void leaveClan(Player player) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (player) {
            synchronized (clan) {
                if (player.clan != clan) return;
                if (!canChangeClan(player)) return;

                if (clan != null) {
                    ClanMember cm = clan.getClanMember((int) player.id);
                    if (cm != null) {
                        if (clan.isLeader(player)) {
                            Service.getInstance().sendThongBao(player, "Phải nhường chức bang chủ trước khi rời");
                            return;
                        }
                        ClanMessage cmg = new ClanMessage(clan);
                        cmg.type = 0;
                        cmg.role = clan.getRole(player);
                        cmg.color = ClanMessage.BLACK;
                        cmg.playerId = (int) player.id;
                        cmg.playerName = player.name;
                        cmg.text = player.name + " đã rời khỏi bang.";
                        cmg.color = ClanMessage.RED;

                        clan.removeClanMember(cm);
                        clan.removeMemberOnline(cm, null);
                        cm.clan = null;
                        cm = null;
                        player.clan = null;
                        player.clanMember = null;
                        ClanService.gI().sendMyClan(player);
                        ClanService.gI().sendClanId(player);
                        Service.getInstance().sendFlagBag(player);
                        Service.getInstance().sendThongBao(player, "Bạn đã rời khỏi bang");
                        ItemTimeService.gI().removeTextDoanhTrai(player);

                        clan.sendMyClanForAllMember();
                        clan.addClanMessage(cmg);
                        clan.sendMessageClan(cmg);
                    }
                }

            }
        }
    }

    // Cắt chức
    public void catChuc(Player player, int memberId) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (clan) {
            if (player.clan != clan) return;

            if (clan != null) {
                if (player.clan.isLeader(player)) {
                    ClanMember cm = clan.getClanMember(memberId);
                    if (cm != null && cm.role == Clan.DEPUTY && cm.id != player.id) {
                        ClanMember leader = clan.getLeader();
                        ClanMessage cmg = new ClanMessage(clan);
                        cmg.type = 0;
                        cmg.role = leader.role;
                        cmg.playerId = leader.id;
                        cmg.playerName = leader.name;
                        cmg.text = "Cắt chức phó bang của " + cm.name;
                        cmg.color = ClanMessage.RED;

                        cm.role = Clan.MEMBER;
                        clan.sendMyClanForAllMember();

                        clan.addClanMessage(cmg);
                        clan.sendMessageClan(cmg);
                    }
                }
            }

        }
    }

    // Đuổi khỏi bang
    public void kickOut(Player player, int memberId) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (player) {
            synchronized (clan) {
                if (player.clan != clan) return;
                if (memberId == player.id) return;

                ClanMember cm = clan.getClanMember(memberId);
                if (cm == null || cm.role == Clan.LEADER || (clan.getPlayerOnline(memberId) != null && !canChangeClan(clan.getPlayerOnline(memberId)))) return;
                if (clan != null && cm != null
                        && (clan.isLeader(player) || clan.isDeputy(player) && cm.role == Clan.MEMBER)) {
                    Player plKicked = clan.getPlayerOnline(memberId);
                    if (plKicked == null && !removeClanPlayer(memberId, clan.id)) return;
                    ClanMember cmKick = clan.getClanMember((int) player.id);
                    ClanMessage cmg = new ClanMessage(clan);
                    cmg.type = 0;
                    cmg.role = cmKick.role;
                    cmg.playerId = cmKick.id;
                    cmg.playerName = cmKick.name;
                    cmg.text = "Đuổi " + cm.name + " ra khỏi bang.";
                    cmg.color = ClanMessage.RED;

                    clan.removeClanMember(cm);
                    clan.removeMemberOnline(cm, null);
                    cm.clan = null;
                    cm = null;
                    if (plKicked != null) {
                        plKicked.clan = null;
                        plKicked.clanMember = null;
                        ClanService.gI().sendMyClan(plKicked);
                        ClanService.gI().sendClanId(plKicked);
                        Service.getInstance().sendFlagBag(plKicked);
                        Service.getInstance().sendThongBao(plKicked, "Bạn đã bị đuổi khỏi bang");
                        ItemTimeService.gI().removeTextDoanhTrai(plKicked);
                    }
                    clan.sendMyClanForAllMember();

                    clan.addClanMessage(cmg);
                    clan.sendMessageClan(cmg);
                }

            }
        }
    }

    private boolean removeClan(int clanId) {
        Connection con = null;
        try {
            con = openClanConnection();
            removeClan(con, clanId);
            return true;
        } catch (Exception error) {
            Log.error(ClanService.class, error);
            return false;
        } finally {
            closeClanConnection(con);
        }
    }

    Connection openClanConnection() throws java.sql.SQLException {
        return DBService.gI().getConnectionForClan();
    }

    private void closeClanConnection(Connection con) {
        // A pool release failure cannot undo a committed membership change.
        if (con != null) try { con.close(); } catch (java.sql.SQLException error) { Log.error(ClanService.class, error); }
    }

    void removeClan(Connection con, int clanId) throws java.sql.SQLException {
        boolean ownTransaction = con.getAutoCommit();
        java.sql.Savepoint savepoint = null;
        if (ownTransaction) con.setAutoCommit(false);
        else savepoint = con.setSavepoint();
        try {
            // Close statements before committing; a close failure can still roll back all writes.
            try (PreparedStatement members = con.prepareStatement("UPDATE player SET clan_id_sv" + Manager.SERVER
                    + " = -1 WHERE clan_id_sv" + Manager.SERVER + " = ?");
                 PreparedStatement clan = con.prepareStatement("DELETE FROM clan_sv" + Manager.SERVER + " WHERE id = ?")) {
                members.setInt(1, clanId);
                members.executeUpdate();
                clan.setInt(1, clanId);
                if (clan.executeUpdate() != 1) throw new java.sql.SQLException("Missing clan " + clanId);
            }
            if (ownTransaction) con.commit();
            else con.releaseSavepoint(savepoint);
        } catch (java.sql.SQLException error) {
            try {
                if (ownTransaction) con.rollback();
                else con.rollback(savepoint);
            } catch (java.sql.SQLException rollback) { error.addSuppressed(rollback); }
            throw error;
        } finally {
            if (ownTransaction) try { con.setAutoCommit(true); } catch (java.sql.SQLException error) { Log.error(ClanService.class, error); }
        }
    }

    private boolean removeClanPlayer(int playerId, int clanId) {
        Connection con = null;
        try {
            con = openClanConnection();
            con.setAutoCommit(false);
            boolean changed;
            try (PreparedStatement ps = con.prepareStatement("UPDATE player SET clan_id_sv" + Manager.SERVER
                    + " = -1 WHERE id = ? AND clan_id_sv" + Manager.SERVER + " = ?")) {
                ps.setInt(1, playerId);
                ps.setInt(2, clanId);
                changed = ps.executeUpdate() == 1;
            }
            con.commit();
            return changed;
        } catch (Exception error) {
            if (con != null) try { con.rollback(); } catch (java.sql.SQLException rollback) { error.addSuppressed(rollback); }
            Log.error(ClanService.class, error);
            return false;
        } finally {
            closeClanConnection(con);
        }
    }

    public boolean contributeCapsules(Player player) {
        synchronized (player) {
            Clan clan = player.clan;
            if (clan == null) return false;
            synchronized (clan) {
                ClanMember member = clan.getClanMember((int) player.id);
                if (player.clan != clan || member == null || member != player.clanMember || member.memberPoint <= 0
                        || clan.clanPoint < 0 || member.clanPoint < 0
                        || member.memberPoint > Integer.MAX_VALUE - clan.clanPoint
                        || member.memberPoint > Integer.MAX_VALUE - member.clanPoint) return false;
                clan.clanPoint += member.memberPoint;
                member.clanPoint += member.memberPoint;
                member.memberPoint = 0;
                return true;
            }
        }
    }

    public boolean upgradeClan(Player player) {
        return upgradeClan(player, false);
    }

    public boolean upgradeClan(Player player, boolean useCapsuleItem) {
        synchronized (player) {
            Clan clan = player.clan;
            if (clan == null || player.beforeDispose || player.isDisposed() || player.isUseMaBaoVe) return false;
            synchronized (clan) {
                if (player.clan != clan || !clan.isLeader(player) || clan.level >= 5 || clan.level < 0
                        || clan.maxMember >= Byte.MAX_VALUE) return false;
                if (useCapsuleItem) {
                    List<Item> capsules = InventoryService.gI().getListItem(player, 2137);
                    if (capsules.stream().mapToLong(item -> Math.max(0, item.quantity)).sum() < 100) return false;
                    int remaining = 100;
                    for (Item capsule : capsules) {
                        int used = Math.min(remaining, Math.max(0, capsule.quantity));
                        InventoryService.gI().subQuantityItemsBag(player, capsule, used);
                        remaining -= used;
                        if (remaining == 0) break;
                    }
                } else {
                    if (clan.clanPoint < 1000) return false;
                    clan.clanPoint -= 1000;
                }
                clan.level++;
                clan.maxMember++;
                return true;
            }
        }
    }

    // Phong phó bang
    public void phongPho(Player player, int memberId) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (clan) {
            if (player.clan != clan) return;

            if (clan != null && clan.isLeader(player)) {
                ClanMember cm1 = clan.getClanMember(memberId);
                if (cm1 != null && cm1.role == Clan.MEMBER) {
                    ClanMember cm2 = clan.getClanMember((int) player.id);
                    ClanMessage cmg = new ClanMessage(clan);
                    cmg.type = 0;
                    cmg.role = cm2.role;
                    cmg.playerId = cm2.id;
                    cmg.playerName = cm2.name;
                    cmg.text = "Phong phó bang cho " + cm1.name;
                    cmg.color = ClanMessage.RED;

                    cm1.role = Clan.DEPUTY;
                    clan.sendMyClanForAllMember();

                    clan.addClanMessage(cmg);
                    clan.sendMessageClan(cmg);

                } else {
                    Service.getInstance().sendThongBao(player, "Không thể thực hiện");
                }
            }

        }
    }

    // Phong chủ bang
    public void phongPc(Player player, int memberId) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (clan) {
            if (player.clan != clan) return;

            if (clan != null && clan.isLeader(player)) {
                ClanMember leader = clan.getLeader();
                ClanMember cm = clan.getClanMember(memberId);
                if (cm != null && cm.id != player.id) {
                    ClanMessage cmg = new ClanMessage(clan);
                    cmg.type = 0;
                    cmg.role = leader.role;
                    cmg.playerId = leader.id;
                    cmg.playerName = leader.name;
                    cmg.text = "Nhường chức bang chủ cho " + cm.name;
                    cmg.color = ClanMessage.RED;

                    leader.role = Clan.MEMBER;
                    cm.role = Clan.LEADER;
                    // ClanDAO.updateClanMember(leader);
                    // ClanDAO.updateClanMember(cm);
                    clan.sendMyClanForAllMember();

                    clan.addClanMessage(cmg);
                    clan.sendMessageClan(cmg);

                }
            }

        }
    }

    public void chat(Player player, String text) {
        Clan clan = player.clan;
        if (clan == null) return;
        synchronized (clan) {
            if (player.clan != clan) return;

            if (clan != null) {
                ClanMember cm = clan.getClanMember((int) player.id);
                if (cm != null) {
                    ClanMessage cmg = new ClanMessage(clan);
                    cmg.type = 0;
                    cmg.playerId = cm.id;
                    cmg.playerName = cm.name;
                    cmg.role = cm.role;
                    cmg.text = text;
                    cmg.color = 0;

                    clan.addClanMessage(cmg);
                    clan.sendMessageClan(cmg);
                }
            }

        }
    }

    private void checkDoneTaskJoinClan(Clan clan) {
        if (clan.getMembers().size() >= 3) { // CHECK SỐ THÀNH VIÊN TRONG BANG
            for (Player player : clan.membersInGame) {
                TaskService.gI().checkDoneTaskJoinClan(player);
            }
        }
    }

    public void close() {
        PreparedStatement ps = null;

        try (Connection con = openClanConnection()) {
            ps = con.prepareStatement("update clan_sv" + Manager.SERVER
                    + " set slogan = ?, img_id = ?, power_point = ?, max_member = ?, clan_point = ?, "
                    + "level = ?, members = ? where id = ? limit 1");
            for (Clan clan : Manager.CLANS) {
                synchronized (clan) {
                    JSONArray dataArray = new JSONArray();
                    JSONObject dataObject = new JSONObject();
                    for (ClanMember cm : clan.members) {
                        dataObject.put("id", cm.id);
                        dataObject.put("power", cm.powerPoint);
                        dataObject.put("name", cm.name);
                        dataObject.put("head", cm.head);
                        dataObject.put("body", cm.body);
                        dataObject.put("leg", cm.leg);
                        dataObject.put("role", cm.role);
                        dataObject.put("donate", cm.donate);
                        dataObject.put("receive_donate", cm.receiveDonate);
                        dataObject.put("member_point", cm.memberPoint);
                        dataObject.put("clan_point", cm.clanPoint);
                        dataObject.put("join_time", cm.joinTime);
                        dataObject.put("ask_pea_time", cm.timeAskPea);
                        dataArray.add(dataObject.toJSONString());
                        dataObject.clear();
                    }
                    String member = dataArray.toJSONString();

                    ps.setString(1, clan.slogan);
                    ps.setInt(2, clan.imgId);
                    ps.setLong(3, clan.powerPoint);
                    ps.setByte(4, clan.maxMember);
                    ps.setInt(5, clan.clanPoint);
                    ps.setInt(6, clan.level);
                    ps.setString(7, member);
                    ps.setInt(8, clan.id);
                    ps.addBatch();
                }
                Log.log("SAVE CLAN: " + clan.name + " (" + clan.id + ")");
            }
            ps.executeBatch();
            ps.close();
        } catch (Exception e) {
            Log.error(Clan.class, e, "Có lỗi khi update clan vào db");
        } finally {
            try {
                ps.close();
            } catch (Exception e) {
            }
        }
    }

}
