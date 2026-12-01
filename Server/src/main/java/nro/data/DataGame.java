package nro.data;

import nro.consts.Cmd;
import nro.models.*;
import nro.models.item.HeadAvatar;
import nro.models.map.MapTemplate;
import nro.models.mob.MobTemplate;
import nro.models.npc.NpcTemplate;
import nro.models.skill.NClass;
import nro.models.skill.Skill;
import nro.models.skill.SkillTemplate;
import nro.power.Caption;
import nro.power.CaptionManager;
import nro.resources.Resources;
import nro.server.Manager;
import nro.server.io.Message;
import nro.server.io.Session;
import nro.services.Service;
import nro.utils.FileIO;
import nro.utils.Log;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.TreeMap;
import java.util.function.ToIntFunction;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class DataGame {
    public static byte vsData = 7;
    public static byte vsMap = 8;
    public static byte vsSkill = 5;
    public static byte vsItem = 8;

    /** Versions are advanced by the local part editor after committed DB edits. */
    public static void loadEditorVersions(java.sql.Connection connection) {
        try (java.sql.PreparedStatement statement = connection.prepareStatement(
                "SELECT data_version,item_version FROM admin_editor_state WHERE id=1");
                java.sql.ResultSet rows = statement.executeQuery()) {
            if (rows.next()) {
                vsData = rows.getByte(1);
                vsItem = rows.getByte(2);
            }
        } catch (java.sql.SQLException ignored) {
            // Existing databases without an editor state retain the source versions.
        }
    }

    public static String LINK_IP_PORT = "ThanhBN:localhost:14445:0,0,0";
    private static final String MOUNT_NUM = "733:1,734:2,735:3,743:4,744:5,746:6,795:7,849:8,897:9,920:10,1092:11,1135:12,1148:13,1176:14";
    public static final Map MAP_MOUNT_NUM = new HashMap();

    private static final byte[] dart = FileIO.readFile("resources/ThanhBN/update_data/dart");
    private static final byte[] arrow = FileIO.readFile("resources/ThanhBN/update_data/arrow");
    private static final byte[] effect = FileIO.readFile("resources/ThanhBN/update_data/effect");
    private static final byte[] image = FileIO.readFile("resources/ThanhBN/update_data/image");
    private static final byte[] skill = FileIO.readFile("resources/ThanhBN/update_data/skill");

    static {
        String[] array = MOUNT_NUM.split(",");
        for (String str : array) {
            String[] data = str.split(":");
            short num = (short) (Short.parseShort(data[1]) + 30000);
            MAP_MOUNT_NUM.put(data[0], num);
        }
        Resources.getInstance().init();
    }

    public static void sendVersionGame(Session session) {
        Message msg;
        try {
            msg = Service.getInstance().messageNotMap((byte) 4);
            msg.writer().writeByte(vsData);
            msg.writer().writeByte(vsMap);
            msg.writer().writeByte(vsSkill);
            msg.writer().writeByte(vsItem);
            msg.writer().writeByte(0);
            List<Caption> captions = CaptionManager.getInstance().getCaptions();
            msg.writer().writeByte(captions.size());
            for (Caption caption : captions) {
                msg.writer().writeLong(caption.getPower());
            }
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    // vcData
    public static void updateData(Session session) {
        Message msg;
        try {
            msg = new Message(-87);
            msg.writer().writeByte(vsData);
            msg.writer().writeInt(dart.length);
            msg.writer().write(dart);
            msg.writer().writeInt(arrow.length);
            msg.writer().write(arrow);
            msg.writer().writeInt(effect.length);
            msg.writer().write(effect);
            msg.writer().writeInt(image.length);
            msg.writer().write(image);
            byte[] dataPart = PartManager.getInstance().getData();
            msg.writer().writeInt(dataPart.length);
            msg.writer().write(dataPart);
            msg.writer().writeInt(skill.length);
            msg.writer().write(skill);

            session.doSendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    // vcMap
    public static void createMap(Session session) {
        Message msg;
        try {
            msg = Service.getInstance().messageNotMap((byte) 6);
            msg.writer().writeByte(vsMap);
            TemplatePacket.write(msg.writer(), Manager.MAP_TEMPLATES, Manager.NPC_TEMPLATES, Manager.MOB_TEMPLATES);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Log.error(DataGame.class, e);
        }
    }

    /** Client catalogs use array positions as IDs, including gaps in the DB. */
    public static final class TemplatePacket {
        private TemplatePacket() { }

        private static <T> TreeMap<Integer, T> index(Iterable<T> rows, ToIntFunction<T> id, int maxCount) {
            TreeMap<Integer, T> result = new TreeMap<>();
            for (T row : rows) {
                if (row == null) continue;
                int key = id.applyAsInt(row);
                if (key < 0 || key >= maxCount || result.putIfAbsent(key, row) != null) {
                    throw new IllegalArgumentException("Invalid or duplicate client template ID: " + key);
                }
            }
            return result;
        }

        public static void write(DataOutputStream out, MapTemplate[] maps,
                List<NpcTemplate> npcs, List<MobTemplate> mobs) throws IOException {
            var mapIndex = index(java.util.Arrays.asList(maps), row -> row.id, 255);
            var npcIndex = index(npcs, row -> row.id, 127);
            var mobIndex = index(mobs, row -> row.id, 127);
            int count = mapIndex.isEmpty() ? 0 : mapIndex.lastKey() + 1;
            out.writeByte(count);
            for (int id = 0; id < count; id++) {
                MapTemplate row = mapIndex.get(id);
                out.writeUTF(row == null ? "" : row.name);
            }
            count = npcIndex.isEmpty() ? 0 : npcIndex.lastKey() + 1;
            out.writeByte(count);
            for (int id = 0; id < count; id++) {
                NpcTemplate row = npcIndex.get(id);
                out.writeUTF(row == null ? "" : row.name);
                out.writeShort(row == null ? -1 : row.head);
                out.writeShort(row == null ? -1 : row.body);
                out.writeShort(row == null ? -1 : row.leg);
                out.writeByte(0);
            }
            count = mobIndex.isEmpty() ? 0 : mobIndex.lastKey() + 1;
            out.writeByte(count);
            for (int id = 0; id < count; id++) {
                MobTemplate row = mobIndex.get(id);
                out.writeByte(row == null ? 0 : row.type);
                out.writeUTF(row == null ? "" : row.name);
                out.writeInt(row == null ? 0 : row.hp);
                out.writeByte(row == null ? 0 : row.rangeMove);
                out.writeByte(row == null ? 0 : row.speed);
                out.writeByte(row == null ? 0 : row.dartType);
            }
        }
    }

    public static void requestMobTemplate(Session session, int id) {

        Message msg;
        try {
            byte[] mob = FileIO.readFile("mob/x" + session.zoomLevel + "/" + id);
            msg = new Message(11);
            msg.writer().writeByte(id);
            msg.writer().write(mob);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    // vcSkill
    public static void updateSkill(Session session) {
        Message msg;
        try {
            msg = new Message(-28);
            // msg.writer().write(FileIO.readFile("data/1632811838545_-28_7_r"));

            msg.writer().writeByte(7);
            msg.writer().writeByte(vsSkill);
            msg.writer().writeByte(0); // count skill option

            msg.writer().writeByte(Manager.NCLASS.size());
            for (NClass nClass : Manager.NCLASS) {
                msg.writer().writeUTF(nClass.name);

                msg.writer().writeByte(nClass.skillTemplatess.size());
                for (SkillTemplate skillTemp : nClass.skillTemplatess) {
                    msg.writer().writeByte(skillTemp.id);
                    msg.writer().writeUTF(skillTemp.name);
                    msg.writer().writeByte(skillTemp.maxPoint);
                    msg.writer().writeByte(skillTemp.manaUseType);
                    msg.writer().writeByte(skillTemp.type);
                    msg.writer().writeShort(skillTemp.iconId);
                    msg.writer().writeUTF(skillTemp.damInfo);
                    msg.writer().writeUTF(skillTemp.description);
                    if (skillTemp.id != 0) {
                        msg.writer().writeByte(skillTemp.skillss.size());
                        for (Skill skill : skillTemp.skillss) {
                            msg.writer().writeShort(skill.skillId);
                            msg.writer().writeByte(skill.point);
                            msg.writer().writeLong(skill.powRequire);
                            msg.writer().writeShort(skill.manaUse);
                            if (skill.skillId == 1) {
                                msg.writer().writeInt(5000);
                            } else {
                                msg.writer().writeInt(skill.coolDown);
                            }
                            msg.writer().writeShort(skill.dx);
                            msg.writer().writeShort(skill.dy);
                            msg.writer().writeByte(skill.maxFight);
                            msg.writer().writeShort(skill.damage);
                            msg.writer().writeShort(skill.price);
                            msg.writer().writeUTF(skill.moreInfo);
                        }
                    } else {
                        // Thêm 2 skill trống 105, 106
                        msg.writer().writeByte(skillTemp.skillss.size() + 2);
                        for (Skill skill : skillTemp.skillss) {
                            msg.writer().writeShort(skill.skillId);
                            msg.writer().writeByte(skill.point);
                            msg.writer().writeLong(skill.powRequire);
                            msg.writer().writeShort(skill.manaUse);
                            if (skill.skillId == 1) {
                                msg.writer().writeInt(5000);
                            } else {
                                msg.writer().writeInt(skill.coolDown);
                            }
                            msg.writer().writeShort(skill.dx);
                            msg.writer().writeShort(skill.dy);
                            msg.writer().writeByte(skill.maxFight);
                            msg.writer().writeShort(skill.damage);
                            msg.writer().writeShort(skill.price);
                            msg.writer().writeUTF(skill.moreInfo);
                        }
                        for (int i = 105; i <= 106; i++) {
                            msg.writer().writeShort(i);
                            msg.writer().writeByte(0);
                            msg.writer().writeLong(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeInt(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeByte(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeShort(0);
                            msg.writer().writeUTF("");
                        }
                    }
                }
            }
            session.doSendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Log.error(DataGame.class, e);
        }
    }

    public static void sendDataImageVersion(Session session) {
        Message msg;
        try {
            msg = new Message(-111);
            msg.writer()
                    .write(FileIO
                            .readFile("resources/ThanhBN/data/data_img_version/x" + session.zoomLevel + "/img_version"));
            session.doSendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Log.error(DataGame.class, e);
        }
    }

    public static void sendDataItemBG(Session session) {
        Message msg;
        try {
            byte[] item_bg = FileIO.readFile("resources/bg_data");
            msg = new Message(Cmd.ITEM_BACKGROUND);
            msg.writer().write(item_bg);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public static void sendTileSetInfo(Session session) {
        Message msg;
        try {
            msg = new Message(-82);
            msg.writer().write(FileIO.readFile("resources/ThanhBN/map/tile_set_info"));
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    // data vẽ map
    public static void sendMapTemp(Session session, int id) {
        Message msg;
        try {
            msg = Service.getInstance().messageNotMap(Cmd.REQUEST_MAPTEMPLATE);
            msg.writer().write(FileIO.readFile("resources/map/" + id));
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Log.error(DataGame.class, e);
        }
    }

    // head-avatar
    public static void sendHeadAvatar(Message msg) {
        try {
            msg.writer().writeShort(Manager.HEAD_AVATARS.size());
            for (HeadAvatar ha : Manager.HEAD_AVATARS) {
                msg.writer().writeShort(ha.headId);
                msg.writer().writeShort(ha.avatarId);
            }
        } catch (Exception e) {
        }
    }

    public static void sendLinkIP(Session session) {
        Message msg;
        try {
            msg = new Message(-29);
            msg.writer().writeByte(2);
            msg.writer().writeUTF(LINK_IP_PORT);
            msg.writer().writeByte(1);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }
}
