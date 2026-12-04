package nro.models.boss.broly;

import nro.models.boss.Boss;
import nro.models.boss.BossData;
import nro.models.boss.BossFactory;
import nro.models.player.Pet;
import nro.models.player.Player;
import nro.server.ServerNotify;
import nro.services.PetService;
import nro.services.func.ChangeMapService;
import nro.utils.Util;

public class SuperBroly extends Boss {
    public SuperBroly() {
        super(BossFactory.SUPER_BROLY_RED, BossData.SUPER_BROLY_RED);
    }

    @Override
    public void joinMap() {
        this.zone = getMapCanJoin(mapJoin[Util.nextInt(0, mapJoin.length - 1)]);
        if (this.zone == null) {
            return;
        }
        int x = Util.nextInt(50, this.zone.map.mapWidth - 50);
        ChangeMapService.gI().changeMap(this, this.zone, x, this.zone.map.yPhysicInTop(x, 0));
        if (this.pet == null) {
            PetService.gI().createNewPet(this, false, false, false, false, false, false);
            this.pet.nPoint.power = Broly.SUPER_BROLY_RED_PET_POWER;
            this.pet.status = Pet.FOLLOW;
        }
        this.pet.joinMapMaster();
        ServerNotify.gI().notify("Boss " + this.name + " vừa xuất hiện tại " + this.zone.map.mapName + "");
    }

    @Override
    public void respawn() {
        super.respawn();
        this.plAttack = null;
    }

    @Override
    public void leaveMap() {
        if (this.pet != null) {
            this.pet.dispose();
            this.pet = null;
        }
        super.leaveMap();
    }

    @Override
    public void dispose() {
        leaveMap();
        super.dispose();
    }

    @Override
    public void die() {
        this.secondTimeRestToNextTimeAppear = 200;
        super.die();
    }

    @Override
    public void rewards(Player pl) {
        if (pl instanceof Pet pet) {
            pl = pet.master;
        }
        if (pl == null || !pl.isPl()) {
            return;
        }
        synchronized (pl) {
            if (pl.pet == null) {
                PetService.gI().createNewPet(pl, false, false, false, false, false, false);
                pl.pet.nPoint.power = Broly.SUPER_BROLY_RED_PET_POWER;
            }
        }
    }

    @Override
    protected boolean useSpecialSkill() {
        return false;
    }

    @Override
    public void checkPlayerDie(Player pl) {

    }

    @Override
    public void initTalk() {

    }
}
