package nro.models.player;

import lombok.Setter;
import nro.manager.MiniPetManager;
import nro.models.item.MinipetTemplate;
import nro.services.MapService;
import nro.services.Service;
import nro.utils.Log;
import nro.utils.Util;
import nro.services.PlayerService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
/**
 * @author outcast c-cute hột me 😳
 */
public class MiniPet extends Player {
private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    public static final byte FOLLOW = 0;

    public static final byte GOHOME = 1;

    public Player master;

    public byte status = 0;

    @Setter
    private short head, body, leg;

    public static void callMiniPet(Player pl, int itemID) {
        MinipetTemplate mapping = MiniPetManager.gI().findByID(itemID);
        if (mapping == null || mapping.getHead() < 0 || mapping.getBody() < 0 || mapping.getLeg() < 0) {
            return;
        }
        MiniPet miniPet = pl.minipet;
        if (miniPet == null || miniPet.isDisposed()) {
            miniPet = new MiniPet(pl, itemID);
        } else {
            miniPet.changeStatus(FOLLOW);
        }
        miniPet.setPart(itemID);
        if (pl.zone != null) {
            miniPet.joinMapMaster();
        }
        Player pointTarget = pl.isPet && ((Pet) pl).master != null ? ((Pet) pl).master : pl;
        Service.getInstance().point(pointTarget);
    }

    public static void dismissMiniPet(Player pl) {
        if (pl == null) {
            return;
        }
        MiniPet miniPet = pl.minipet;
        if (miniPet == null) {
            return;
        }
        synchronized (miniPet) {
            if (pl.minipet == miniPet) {
                pl.minipet = null;
            }
            miniPet.detachAndDispose();
        }
    }

    private void detachAndDispose() {
        if (this.zone != null) {
            MapService.gI().exitMap(this);
        }
        if (!this.isDisposed()) {
            this.dispose();
        }
    }

    @Override
    public synchronized void dispose() {
        if (this.zone != null) {
            MapService.gI().exitMap(this);
        }
        this.master = null;
        super.dispose();
    }

    public void setPart(int id) {
        MinipetTemplate temp = MiniPetManager.gI().findByID(id);
        if (temp != null) {
            setHead(temp.getHead());
            setBody(temp.getBody());
            setLeg(temp.getLeg());
        }
    }

    @Override
    public int version() {
        return 214;
    }

    @Override
    public short getHead() {
        return head;
    }

    @Override
    public short getBody() {
        return body;
    }

    @Override
    public short getLeg() {
        return leg;
    }

    public MiniPet(Player player, int tempID) {
        this.master = player;
        this.isMiniPet = true;
        this.name = "# ";
        this.gender = 0;
        this.id = master.id - 1000000;
        this.nPoint.hpMax = 5000000;
        this.nPoint.hpg = 5000000;
        this.nPoint.hp = 5000000;
        this.nPoint.setFullHpMp();
        master.minipet = this;
    }

    public synchronized void changeStatus(byte status) {
        if (this.isDisposed() || master == null || master.minipet != this) {
            return;
        }
        reCall();
        this.status = status;
    }

    public synchronized void reCall() {
        Player owner = this.master;
        if (this.isDisposed() || owner == null || owner.isDisposed() || owner.minipet != this) {
            detachAndDispose();
            return;
        }
        nro.models.map.Zone home = MapService.gI().getMapCanJoin(this, owner.gender + 21);
        if (home != null) {
            MapService.gI().goToMap(this, home);
            this.zone.load_Me_To_Another(this);
        }
    }

    public synchronized void joinMapMaster() {
        Player owner = this.master;
        if (this.isDisposed() || owner == null || owner.isDisposed() || owner.minipet != this) {
            detachAndDispose();
            return;
        }
        if (owner.zone != null && !MapService.gI().isMapVS(owner.zone.map.mapId)) {
            this.location.x = owner.location.x + Util.nextInt(-10, 10);
            this.location.y = owner.location.y;
            MapService.gI().goToMap(this, owner.zone);
            this.zone.load_Me_To_Another(this);
        }
    }

    public long lastTimeMoveIdle;
    private int timeMoveIdle;
    public boolean idle;

    private void moveIdle() {
        if (status == GOHOME || master == null || this.isDisposed()) {
            return;
        }
        if (idle && Util.canDoWithTime(lastTimeMoveIdle, timeMoveIdle)) {
            int dir = this.location.x - master.location.x <= 0 ? -1 : 1;
            PlayerService.gI().playerMove(this, master.location.x
                    + Util.nextInt(dir == -1 ? 30 : -50, dir == -1 ? 50 : 30), master.location.y);
            lastTimeMoveIdle = System.currentTimeMillis();
            timeMoveIdle = Util.nextInt(5000, 8000);
        }
    }

    private static boolean hasEquippedMiniPetItem(Player owner) {
        int petSlot = owner.isPet ? Pet.GEN2_SLOT_PET : 11;
        return owner.inventory != null && owner.inventory.itemsBody != null
                && owner.inventory.itemsBody.size() > petSlot
                && owner.inventory.itemsBody.get(petSlot).isNotNullItem()
                && (owner.inventory.itemsBody.get(petSlot).template.type == 18
                    || owner.inventory.itemsBody.get(petSlot).template.type == 21);
    }

    @Override
    public void update() {
        try {
            synchronized (this) {
                Player owner = this.master;
                if (this.isDisposed() || owner == null || owner.isDisposed() || owner.minipet != this) {
                    detachAndDispose();
                    return;
                }
                if (!hasEquippedMiniPetItem(owner)) {
                    if (owner.minipet == this) {
                        owner.minipet = null;
                    }
                    detachAndDispose();
                    return;
                }
                super.update();
                if (owner.zone == null) {
                    if (this.zone != null) {
                        MapService.gI().exitMap(this);
                    }
                    return;
                }
                if (this.zone == null || this.zone != owner.zone) {
                    joinMapMaster();
                }
                moveIdle();
                switch (status) {
                    case FOLLOW:
                        break;
                }
            }
        } catch (Exception e) {
            Log.error(MiniPet.class, e);
        }
    }

    public synchronized void followMaster() {
        Player owner = this.master;
        if (this.isDisposed() || owner == null || owner.minipet != this
                || this.zone == null || this.zone != owner.zone) {
            return;
        }
        switch (this.status) {
            case FOLLOW:
                followMaster(80);
                break;
        }
    }

    private void followMaster(int dis) {
        int mX = master.location.x;
        int mY = master.location.y;
        int disX = this.location.x - mX;
        if (Math.sqrt(Math.pow(mX - this.location.x, 2) + Math.pow(mY - this.location.y, 2)) >= dis) {
            if (disX < 0) {
                this.location.x = mX - Util.nextInt(dis - 1, dis);
            } else {
                this.location.x = mX + Util.nextInt(dis - 1, dis);
            }
            this.location.y = mY;
            PlayerService.gI().playerMove(this, this.location.x, this.location.y);
        }
    }
}
