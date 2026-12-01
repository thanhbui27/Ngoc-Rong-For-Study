/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package nro.resources;

import nro.consts.Cmd;
import nro.data.DataGame;
import nro.resources.entity.EffectData;
import nro.resources.entity.ImageByName;
import nro.resources.entity.MobData;
import nro.server.io.Message;
import nro.server.io.Session;
import nro.utils.FileUtils;
import nro.utils.Log;

import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import nro.server.Manager;
import nro.services.Service;
import nro.utils.FileIO;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 */
public class Resources {

    private static final Resources instance = new Resources();

    public static Resources getInstance() {
        return instance;
    }

    private final List<AbsResources> resourceses;

    public Resources() {
        resourceses = new ArrayList<>();
        resourceses.add(new RNormal());
        // resourceses.add(new RSpecial());
    }

    public void init() {
        for (AbsResources res : resourceses) {
            res.init();
        }
    }

    public byte[] readAllBytes(byte type, String path) {
        AbsResources resources = find(type);
        return resources.readAllBytes(path);
    }

    public List<String> readAllLines(byte type, String path) {
        AbsResources resources = find(type);
        return resources.readAllLines(path);
    }

    public AbsResources find(int type) {
        if (resourceses.size() > 1) {
            if (type >= 2) {
                return resourceses.get(1);
            }
        }
        return resourceses.get(0);
    }

    public void downloadResources(Session session, Message ms) {
        try {
            byte type = ms.reader().readByte();
            if (type == 1) {
                AbsResources res = find(session.typeClient);
                if (res != null) {
                    File root = new File(res.getFolder(), "data/" + session.zoomLevel);
                    ArrayList<File> datas = new ArrayList<>();
                    FileUtils.addPath(datas, root);
                    sendNumberOfFiles(session, (short) datas.size());
                    for (File file : datas) {
                        fileTransfer(session, root, file);
                    }
                    fileTransferCompleted(session);
                }
            }
        } catch (IOException ex) {
            java.util.logging.Logger.getLogger(DataGame.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    public void sendNumberOfFiles(Session session, short size) {
        Message msg;
        try {
            msg = new Message(Cmd.GET_IMAGE_SOURCE);
            msg.writer().writeByte(1);
            msg.writer().writeShort(size);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void fileTransferCompleted(Session session) {
        AbsResources res = find(session.typeClient);
        if (res != null) {
            int[] version = res.getDataVersion();
            Message msg;
            try {
                msg = new Message(Cmd.GET_IMAGE_SOURCE);
                msg.writer().writeByte(3);
                msg.writer().writeInt(version[session.zoomLevel - 1]);
                session.sendMessage(msg);
                msg.cleanup();
            } catch (Exception e) {
                Log.error(DataGame.class, e);
            }
        }
    }

    public void sendResVersion(Session session) {
        try {
            AbsResources res = find(session.typeClient);
            if (res != null) {
                int[] version = res.getDataVersion();
                Message mss = new Message(Cmd.GET_IMAGE_SOURCE);
                DataOutputStream ds = mss.writer();
                ds.writeByte(0);
                ds.writeInt(version[session.zoomLevel - 1]);
                ds.flush();
                session.sendMessage(mss);
                mss.cleanup();
            }
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    public void fileTransfer(Session session, File root, File file) {
        try {
            String strPath = file.getPath();
            strPath = strPath.replace(root.getPath(), "");
            strPath = FileUtils.cutPng(strPath);
            strPath = strPath.replace("\\", "/");
            Message mss = new Message(Cmd.GET_IMAGE_SOURCE);
            DataOutputStream ds = mss.writer();
            ds.writeByte(2);
            ds.writeUTF(strPath);
            byte[] ab = Files.readAllBytes(file.toPath());
            ds.writeInt(ab.length);
            ds.write(ab);
            ds.flush();
            session.sendMessage(mss);
            mss.cleanup();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    public void downloadIconData(Session session, int id) {
        try {
            AbsResources res = find(session.typeClient);
            if (res != null) {
                byte[] data = res.getRawIconData(session.zoomLevel, id);
                Message msg = new Message(Cmd.REQUEST_ICON);
                msg.writer().writeInt(id);
                msg.writer().writeInt(data.length);
                msg.writer().write(data);
                session.sendMessage(msg);
                msg.cleanup();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void downloadBGTemplate(Session session, int id) {
        try {
            AbsResources res = find(session.typeClient);
            if (res != null) {
                byte[] data = res.getRawBGData(session.zoomLevel, id);
                Message msg = new Message(Cmd.BACKGROUND_TEMPLATE);
                msg.writer().writeShort(id);
                msg.writer().writeInt(data.length);
                msg.writer().write(data);
                session.sendMessage(msg);
                msg.cleanup();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void sendSmallVersion(Session session) {
        try {
            AbsResources res = find(session.typeClient);
            if (res != null) {
                byte[][] smallVersion = res.getSmallVersion();
                byte[] data = smallVersion[session.zoomLevel - 1];
                Message ms = new Message(Cmd.SMALLIMAGE_VERSION);
                ms.writer().writeShort(data.length);
                ms.writer().write(data);
                session.sendMessage(ms);
                ms.cleanup();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void sendBGVersion(Session session) {
        try {
            AbsResources res = find(session.typeClient);
            if (res != null) {
                byte[][] backgroundVersion = res.getBackgroundVersion();
                byte[] data = backgroundVersion[session.zoomLevel - 1];
                Message ms = new Message(Cmd.BGITEM_VERSION);
                ms.writer().writeShort(data.length);
                ms.writer().write(data);
                session.sendMessage(ms);
                ms.cleanup();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // public void downloadIBN(Session session, String filename) {
    // try {
    // AbsResources res = find(session.typeClient);
    // ImageByName ibn = res.getIBN(filename);
    // if (ibn != null) {
    // byte[] data = res.getRawIBNData(session.zoomLevel, filename);
    // Message msg = new Message(Cmd.GET_IMG_BY_NAME);
    // msg.writer().writeUTF(ibn.getFilename());
    // msg.writer().writeByte(ibn.getNFame());
    // msg.writer().writeInt(data.length);
    // msg.writer().write(data);
    // System.out.println(ibn.getFilename());
    // session.sendMessage(msg);
    // msg.cleanup();
    // }
    // } catch (Exception e) {
    // e.printStackTrace();
    // }
    // }
    public void sendImageByName(Session session, String imgName) {
        Message msg;
        try {
            msg = new Message(66);
            msg.writer().writeUTF(imgName);
            msg.writer().writeByte(Manager.getNFrameImageByName(imgName));
            byte[] data = FileIO
                    .readFile("resources/ThanhBN/img_by_name/x" + session.zoomLevel + "/" + imgName + ".png");
            msg.writer().writeInt(data.length);
            msg.writer().write(data);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void loadMoData(Session session, int id) {
        try {
            AbsResources res = find(session.typeClient);
            if (res != null) {
                MobData mob = res.getMobData(id);
                if (mob != null) {
                    byte[] data = mob.getDataMob();
                    byte[] imgData = res.getRawMobData(session.zoomLevel, id);
                    Message ms = new Message(Cmd.REQUEST_NPCTEMPLATE);
                    DataOutputStream ds = ms.writer();
                    ds.writeByte(mob.getId());
                    ds.writeByte(mob.getType());
                    ds.writeInt(data.length);
                    ds.write(data);
                    ds.writeInt(imgData.length);
                    ds.write(imgData);
                    ds.writeByte(mob.getTypeData());
                    if (mob.getTypeData() == 1 || mob.getTypeData() == 2) {
                        byte[][] frameBoss = mob.getFrameBoss();
                        ds.writeByte(frameBoss.length);
                        for (byte[] frame : frameBoss) {
                            ds.writeByte(frame.length);
                            ds.write(frame);
                        }
                    }
                    ds.flush();
                    session.sendMessage(ms);
                    ms.cleanup();
                }
            }
        } catch (Exception e) {
        }
    }

    public static void effData(Session session, int id, int... idtemp) {
        int idT = id;
        if (idtemp.length > 0 && idtemp[0] != 0) {
            idT = idtemp[0];
        }
        Message msg;
        try {
            EffectAssetResolver.Asset asset = EffectAssetResolver.load(java.nio.file.Path.of("Eff/effect"), idT, session.zoomLevel);
            byte[] effData = asset.data;
            byte[] effImg = asset.png;
            AbsResources resources = getInstance().find(session.typeClient);
            EffectData definition = resources != null && resources.getEffectDatas() != null
                    ? resources.getEffectData(idT) : null;
            byte type = matchingEffectType(effData, definition);
            if (type > 1 && !session.isVersionAbove(220)) {
                effData = definition.getData(session.version);
                type = 0;
            }
            msg = new Message(-66);
            msg.writer().writeShort(id);
            msg.writer().writeInt(effData.length);
            msg.writer().write(effData);
            msg.writer().writeByte(type);
            msg.writer().writeInt(effImg.length);
            msg.writer().write(effImg);
            session.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    static byte matchingEffectType(byte[] data, EffectData definition) {
        if (definition == null || definition.getType() <= 1) return 0;
        byte[] encoded = definition.getData(220);
        // Legacy files can append two unused bytes after the animation sequence.
        return encoded != null && encoded.length <= data.length
                && java.util.Arrays.equals(data, 0, encoded.length, encoded, 0, encoded.length)
                ? definition.getType() : 0;
    }

    public void loadEffectData(Session session, int id) {
        AbsResources res = find(session.typeClient);
        if (res != null) {
            try {
                int effId = id;
                if (id == 25) {
                    if (session.player != null && session.player.zone != null) {
                        byte effDragon = session.player.zone.effDragon;
                        if (effDragon != -1) {
                            effId = effDragon;
                            if (effId == 60) {
                                if (!session.isVersionAbove(220)) {
                                    effId = 61;
                                }
                            }
                        }
                    }
                }
                EffectData eff = res.getEffectData(effId);
                if (eff != null) {
                    byte[] data = eff.getData(session.version);
                    byte[] imgData = res.getRawEffectData(session.zoomLevel, effId);
                    Message ms = new Message(Cmd.GET_EFFDATA);
                    DataOutputStream ds = ms.writer();
                    ds.writeShort(id);
                    ds.writeInt(data.length);
                    ds.write(data);
                    if (session.isVersionAbove(220)) {
                        ds.writeByte(eff.getType());
                    }
                    ds.writeInt(imgData.length);
                    ds.write(imgData);
                    ds.flush();
                    session.sendMessage(ms);
                    ms.cleanup();
                }
            } catch (Exception e) {
                Log.error("");
            }
        }
    }
}
