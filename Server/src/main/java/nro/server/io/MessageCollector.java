package nro.server.io;

import nro.consts.Cmd;
import nro.server.Client;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.Socket;

/**
 *
 * @author 💖 YTB ThanhBN 💖
 * 
 *
 */
public class MessageCollector implements Runnable {

    private DataInputStream dis;
    private Session session;

    public MessageCollector(Session session, Socket socket) {
        try {
            this.session = session;
            this.dis = new DataInputStream(socket.getInputStream());
        } catch (Exception e) {
        }
    }

    @Override
    public void run() {
        try {
            while (true) {
                Message msg = readMessage();
                session.lastTimeReadMessage = System.currentTimeMillis();
                if (!session.connected && msg.command != Cmd.GET_SESSION_ID) {
                    break;
                }
                try {
                    // Final save/disposal uses this same lock. Finish the accepted action first.
                    synchronized (session) {
                        if (session.closing) break;
                        session.controller.onMessage(session, msg);
                    }
                } catch (Exception e) {
                    /// VMN
                }

                msg.cleanup();
            }
        } catch (Exception ex) {
        }
        Client.gI().kickSession(session);
    }

    private Message readMessage() throws Exception {
        long st = System.currentTimeMillis();
        byte cmd = dis.readByte();
        if (session.connected) {
            cmd = readKey(cmd);
        }
        int size;
        if (session.connected) {
            byte b1 = dis.readByte();
            byte b2 = dis.readByte();
            size = (readKey(b1) & 255) << 8 | readKey(b2) & 255;
        } else {
            size = dis.readUnsignedShort();
        }
        if (size > 1024) {
            throw new IOException("Data too big");
        }
        byte data[] = new byte[size];
        // EOF in the payload is a disconnect, never a partially zero-filled command.
        dis.readFully(data);
        if (session.connected) {
            for (int i = 0; i < data.length; i++) {
                data[i] = readKey(data[i]);
            }
        }
        if (session.logCheck) {
            System.out.println("Time read message: " + (System.currentTimeMillis() - st) + " ms");
        }
        return new Message(cmd, data);
    }

    private byte readKey(byte b) {
        byte i = (byte) ((Session.KEYS[session.curR++] & 255) ^ (b & 255));
        if (session.curR >= Session.KEYS.length) {
            session.curR %= Session.KEYS.length;
        }
        return i;
    }

    void close() throws IOException {
        if (this.dis != null) {
            this.dis.close();
        }
        this.dis = null;
    }
}
