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
))
harness = r'''
using System;
class Vector { public int size(){return 0;} public object elementAt(int i){return null;} }
class Template { public int id; }
class Skill { public Template template=new Template(); }
class Panel { public object cp; public void hide(){} }
class GameCanvas { public static Panel panel=new Panel(),panel2=new Panel(); }
class ServerEffect { public static void addServerEffect(int a, Char c,int b){} }
class GameScr {
    static GameScr instance=new GameScr(); public static GameScr gI(){return instance;}
    public static Vector vCharInMap=new Vector(); public static bool isHaveSelectSkill;
    public object center; public int auto;
}
class Char {
    public bool me=true,meDead,isDie,isLockMove,isMonkeyFlag,isWaitMonkey,isSetPos,telePortSkill,isTeleport;
    public bool isFlyAndCharge,isStandAndCharge,isUseSkillAfterCharge,isCreateDark,hasSendAttack;
    public int isMonkey,statusMe,cp1,cp2,cp3,cHP,cMP,cHPFull=1000,cMPFull=500;
    public int testCharId,killCharId,cTypePk,tpos,cvx,cvy;
    public short xPos,yPos; public sbyte typePos;
    public object currentMovePoint,endMovePointCommand,skillPaint,skillPaintRandomPaint,dart,arr,effPaints,attMobs,attChars;
    public Skill myskill=new Skill();
    /*METHODS*/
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
    }
}
'''.replace('/*METHODS*/', methods)
with tempfile.TemporaryDirectory(prefix='nro-dctt-revival-') as directory:
    directory = Path(directory)
    cs, exe = directory / 'Check.cs', directory / 'Check.exe'
    cs.write_text(harness, encoding='utf-8')
    subprocess.run(['C:/Windows/Microsoft.NET/Framework64/v4.0.30319/csc.exe',
                    '/nologo', '/warn:0', '/out:' + str(exe), str(cs)], check=True)
    subprocess.run([str(exe)], check=True)
