"""Exercise actual client death/revival/position methods without a live account."""
from pathlib import Path
import subprocess
import tempfile
from test_skill_switch import method

client = Path(__file__).resolve().parents[3] / 'NroHihi/Assets/Scripts'
source = (client / 'Char.cs').read_text(encoding='utf-8')
methods = '\n'.join(method(source, signature) for signature in (
    'public void clearPendingCombatMovement()',
    'public void startDie(short toX, short toY)',
    'public void liveFromDead()',
    'public void setPos(short xPos, short yPos, sbyte typePos)',
    'public void stopUseChargeSkill()',
    'public void setResetPoint(int x, int y)',
    'private void updateResetPoint()',
    'public bool isInWaypoint()',
))
position_update = method(source, 'if (isSetPos)')
movement = method((client / 'Service.cs').read_text(encoding='utf-8'), 'public void charMove()')
harness = r'''
using System;
class Vector { public object item; public int size(){return item==null?0:1;} public object elementAt(int i){return item;} }
class Waypoint { public int minX=0,maxX=400,minY=0,maxY=400; public bool isEnter; }
class TileMap {
    public static int size=24,mapID,pxh=400; public static bool air;
    public static Vector vGo=new Vector(); public static bool isInAirMap(){return air;}
    public static int tileTypeAtPixel(int x,int y){return 2;}
    public static int tileTypeAt(int x,int y){return 2;}
}
class InfoDlg { public static void hide(){} }
class Res { public static int abs(int n){return Math.Abs(n);} }
class Controller { public static bool isStopReadMessage; }
class Writer { public void writeByte(sbyte n){} public void writeShort(int n){} }
class Message { public Message(sbyte n){} public Writer writer(){return new Writer();} public void cleanup(){} }
class Session { public int sent; public void sendMessage(Message m){sent++;} }
class Cout { public static void LogError(string s){throw new Exception(s);} }
class Service {
    static Service instance=new Service(); public static Service gI(){return instance;}
    public Session session=new Session();
    /*MOVEMENT*/
}
class Template { public int id; }
class Skill { public Template template=new Template(); }
class Panel { public object cp; public void hide(){} }
class GameCanvas { public static Panel panel=new Panel(),panel2=new Panel(); public static void clearAllPointerEvent(){} }
class ServerEffect {
    public static void addServerEffect(int a, Char c,int b){}
    public static void addServerEffect(int a,int x,int y,int b){}
}
class GameScr {
    static GameScr instance=new GameScr(); public static GameScr gI(){return instance;}
    public static Vector vCharInMap=new Vector(); public static bool isHaveSelectSkill;
    public object center; public int auto,twMp; public bool isInjureMp; public static int tickMove;
}
class Char {
    static Char actor; public static Char myCharz(){return actor;}
    public static bool ischangingMap,isLockKey;
    public int cx=100,cy=100,cxSend=100,cySend=100,cdir,cdirSend,cactFirst,cMPGoc,cf;
    public bool canFly,isHaveMount,isUsePlane;
    public bool me=true,meDead,isDie,isLockMove,isMonkeyFlag,isWaitMonkey,isSetPos,telePortSkill,isTeleport;
    public bool isFlyAndCharge,isStandAndCharge,isUseSkillAfterCharge,isCreateDark,hasSendAttack;
    public int isMonkey,statusMe,cp1,cp2,cp3,cHP,cMP,cHPFull=1000,cMPFull=500;
    public int testCharId,killCharId,cTypePk,tpos,cvx,cvy;
    public short xPos,yPos; public sbyte typePos;
    public object currentMovePoint,endMovePointCommand,skillPaint,skillPaintRandomPaint,dart,arr,effPaints,attMobs,attChars;
    public Skill myskill=new Skill();
    /*METHODS*/
    public void Tick(){
        /*POSITION_UPDATE*/
        if(statusMe==16)updateResetPoint();
    }
    static Char NewActor(){
        actor=new Char{statusMe=1,cHP=1000,cMP=500};ischangingMap=true;isLockKey=false;
        Service.gI().session.sent=0;return actor;
    }
    static void CheckMovement(Char c,string reason){
        c.cx=300;c.cy=200;Service.gI().charMove();
        Require(Service.gI().session.sent>0&&c.cxSend==300&&c.cySend==200,reason);
    }
    public void Seed(){
        isSetPos=telePortSkill=isTeleport=true; tpos=1; xPos=10;yPos=20;
        currentMovePoint=endMovePointCommand=skillPaint=skillPaintRandomPaint=dart=arr=effPaints=attMobs=attChars=new object();
        cvx=cvy=10; isStandAndCharge=true;GameScr.gI().auto=1;
    }
    public bool Clean(){return !isSetPos&&!telePortSkill&&!isTeleport&&tpos==0&&currentMovePoint==null
        &&endMovePointCommand==null&&skillPaint==null&&skillPaintRandomPaint==null&&dart==null&&arr==null
        &&effPaints==null&&attMobs==null&&attChars==null&&cvx==0&&cvy==0&&!isStandAndCharge&&GameScr.gI().auto==0;}
    static void Require(bool value,string text){if(!value)throw new Exception(text);}
    static void Main(){
        var c=new Char();c.Seed();c.startDie(100,200);
        Require(c.Clean()&&c.statusMe==5&&c.isLockMove&&c.cp2==100&&c.cp3==200,"Death kept old cast/position");
        c.meDead=true;c.setPos(10,20,1);Require(!c.isSetPos,"Late teleport revived a dead character");
        c.Seed();c.liveFromDead();Require(c.Clean()&&!c.meDead&&!c.isLockMove&&c.statusMe==1,"Revival retained stale cast");
        c.setPos(300,400,1);Require(c.isSetPos&&c.xPos==300&&c.yPos==400,"New teleport rejected after revival");
        c.clearPendingCombatMovement();Require(c.Clean(),"Map transition kept pending position");
        Console.WriteLine("PASS: death, late teleport, revival, fresh teleport and map cleanup.");

        c=NewActor();c.setResetPoint(100,200);
        c.setPos(100,200,1);c.Tick();
        Require(c.statusMe==1&&!ischangingMap,"DCTT interrupted reset but retained the map movement gate");
        CheckMovement(c,"Movement was not sent after interrupted map reset");
        for(int i=0;i<100;i++)c.Tick();
        Require(c.cx==300&&!ischangingMap,"Old reset pulled the character back again");

        c=NewActor();c.setResetPoint(100,200);c.startDie(100,200);c.meDead=true;
        c.setPos(100,200,1);Require(!c.isSetPos,"Late teleport accepted during reset/death");
        c.liveFromDead();CheckMovement(c,"Death/revival retained the rejected-map movement gate");

        c=NewActor();c.setResetPoint(100,200);TileMap.vGo.item=new Waypoint();
        Require(!c.isInWaypoint(),"Reset animation can retry the rejected waypoint");
        TileMap.air=true;c.cy=380;
        Require(!c.isInWaypoint(),"Air-map boundary can retry during reset animation");
        TileMap.air=false;c.cy=100;
        for(int i=0;i<100;i++)c.Tick();
        Require(c.statusMe==1&&c.cx==100&&c.cy==200&&!ischangingMap,"Normal reset failed to complete");
        Require(c.isInWaypoint(),"Waypoint remained disabled after reset");
        CheckMovement(c,"Normal reset did not restore movement packets");

        c=NewActor();c.setResetPoint(120,100);
        Require(c.cx==120&&!ischangingMap,"Same-height reset retained map gate");
        CheckMovement(c,"Same-height reset blocked movement");

        c=NewActor();c.setPos(100,200,1);c.Tick();c.cx=300;Service.gI().charMove();
        Require(ischangingMap&&Service.gI().session.sent==0,"DCTT must not unlock a real pending map transfer");
        Console.WriteLine("PASS: DCTT/reset race, death/revival during reset, normal/air waypoints, normal/same-height reset and active map-transfer guard.");
    }
}
'''.replace('/*METHODS*/', methods).replace('/*POSITION_UPDATE*/', position_update).replace('/*MOVEMENT*/', movement)
with tempfile.TemporaryDirectory(prefix='nro-dctt-revival-') as directory:
    directory = Path(directory)
    cs, exe = directory / 'Check.cs', directory / 'Check.exe'
    cs.write_text(harness, encoding='utf-8')
    subprocess.run(['C:/Windows/Microsoft.NET/Framework64/v4.0.30319/csc.exe',
                    '/nologo', '/warn:0', '/out:' + str(exe), str(cs)], check=True)
    subprocess.run([str(exe)], check=True)
