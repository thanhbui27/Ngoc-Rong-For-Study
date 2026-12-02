"""Exercise the real client selection methods without launching Unity or a game session."""
import argparse
from pathlib import Path
import subprocess
import tempfile


def method(source, signature):
    start = source.index(signature)
    brace = source.index("{", start)
    depth = 1
    end = brace + 1
    while depth:
        depth += (source[end] == "{") - (source[end] == "}")
        end += 1
    return source[start:end]


HARNESS = r'''
using System;
using System.Collections.Generic;
public class SkillTemplate {
    public int id, type = 1, maxPoint = 7, manaUseType;
}
public class Skill {
    public SkillTemplate template = new SkillTemplate();
    public int point = 1, manaUse;
    public long lastTimeUseThisSkill;
}
public class SkillPaint { }
public class Task { public int taskId = 9; }
public class Info {
    public int warnings;
    public void addInfo(string message, int type) { warnings++; }
}
public static class mResources { public static string SKILL_FAIL = "locked", NOT_ENOUGH_MP = "mana"; }
public static class GameCanvas { public static void startOKDlg(string message) { } }
public static class Res { public static void outz(string message) { } }
public class Service {
    public static Service instance = new Service();
    public List<int> selections = new List<int>();
    public static Service gI() { return instance; }
    public void selectSkill(int id) { selections.Add(id); }
}
public class Char {
    public static Char actor = new Char();
    public static Char myCharz() { return actor; }
    public Task taskMaint = new Task();
    public Skill myskill;
    public long cMP = 9000, cMPFull = 10000;
    public bool me = true, isCreateDark;
    public object charFocus;
    public int animations;
    public bool isSelectingSkillUseAlone() { return myskill.template.type == 3; }
    public bool isSelectingSkillBuffToPlayer() { return myskill.template.type == 2; }
    public bool isUseSkillSpec() { return myskill.template.type == 4; }
    public bool focusToAttack() { return true; }
    public void sendNewAttack(int id) { }
    public void setSkillPaint(SkillPaint paint, int type) {
        /*CAST_GUARD*/
        // Boundary after the actual early guard, before animation/resource mutation.
        animations++; cMP -= myskill.manaUse; myskill.lastTimeUseThisSkill = 123;
    }
}
public class GameScr {
    public static GameScr instance = new GameScr();
    public static Info info1 = new Info();
    public Skill lastSkill;
    public int auto, selectedIndexSkill, fires;
    public bool doSeleckSkillFlag, charging;
    public static GameScr gI() { return instance; }
    public bool isCharging() { return charging; }
    public static void setSkillBarPosition() { }
    public void saveRMSCurrentSkill(int id) { }
    public void resetButton() { }
    public void doUseSkillNotFocus(Skill skill) { }
    void doFire(bool shortcut, bool waypoint) { fires++; }
    /*SELECTION_METHODS*/
}
public static class Check {
    static int count;
    static void Require(bool value, string message) {
        count++; if (!value) throw new Exception(message);
    }
    static Skill Skill(int id, int cost, int manaType) {
        var skill = new Skill { manaUse = cost };
        skill.template.id = id; skill.template.manaUseType = manaType;
        return skill;
    }
    static GameScr Reset(Skill selected, long mp) {
        Char.actor = new Char { myskill = selected, cMP = mp };
        Service.instance = new Service(); GameScr.info1 = new Info();
        GameScr.instance = new GameScr { lastSkill = selected };
        return GameScr.instance;
    }
    public static void Main() {
        var teleport = Skill(20, 50000, 0);
        var punch = Skill(0, 70, 0); var beam = Skill(1, 700, 0);
        var game = Reset(teleport, 9000);
        game.doSelectSkill(punch, true);
        Require(game.fires == 1, "DCTT -> punch selected but did not attack on the first click");
        Require(Service.instance.selections.Count == 1 && Service.instance.selections[0] == 0,
            "Punch selection was not sent before attacking");
        game.doSelectSkill(beam, true);
        Require(game.fires == 2 && Char.actor.myskill == beam, "Punch -> beam stopped at selection");
        game.doSelectSkill(punch, true);
        Require(game.fires == 3 && Char.actor.myskill == punch, "Beam -> punch stopped at selection");

        game = Reset(punch, 9000);
        game.doSelectSkill(teleport, true);
        Require(Char.actor.myskill == punch && game.lastSkill == punch, "Rejected DCTT replaced the selected skill");
        Require(game.fires == 0 && Service.instance.selections.Count == 0, "Rejected DCTT sent a selection/cast");
        Require(teleport.lastTimeUseThisSkill == 0 && Char.actor.cMP == 9000, "Rejected cast consumed MP or cooldown");
        game.doSelectSkill(beam, true);
        Require(game.fires == 1 && Char.actor.myskill == beam, "Cannot use an affordable beam after rejected DCTT");
        game.doSelectSkill(punch, true);
        Require(game.fires == 2 && Char.actor.myskill == punch, "Cannot use an affordable punch after rejected DCTT");

        foreach (int id in new[] {20, 0, 1, 27}) {
            var skill = Skill(id, 100, 0); Reset(skill, 99);
            Char.actor.setSkillPaint(new SkillPaint(), 0);
            Require(Char.actor.animations == 0 && Char.actor.cMP == 99 && skill.lastTimeUseThisSkill == 0,
                "Last-moment mana rejection started animation/cooldown for skill " + id);
            Require(GameScr.info1.warnings == 1, "Missing mana warning");
        }
        Reset(punch, 9000); Char.actor.setSkillPaint(new SkillPaint(), 0);
        Require(Char.actor.animations == 1, "Affordable casts were blocked");
        var percent = Skill(6, 50, 1); game = Reset(punch, 4999);
        Require(!game.hasEnoughMp(percent), "Percentage cost accepted below threshold");
        Char.actor.cMP = 5000; Require(game.hasEnoughMp(percent), "Exact percentage threshold rejected");
        var allMp = Skill(10, 0, 2); Char.actor.cMP = 0;
        Require(!game.hasEnoughMp(allMp), "All-MP skill accepted zero MP");
        Char.actor.cMP = 1; Require(game.hasEnoughMp(allMp), "All-MP skill rejected positive MP");
        Require(!game.hasEnoughMp(null), "Null skill accepted");
        game = Reset(punch, 9000); game.charging = true; game.doSelectSkill(beam, true);
        Require(Char.actor.myskill == punch && game.fires == 0, "Real charging lock was bypassed");
        Console.WriteLine("Skill selection and mana guards: " + count + " assertions passed.");
    }
}
'''


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--client", type=Path, default=Path(__file__).resolve().parents[3] / "NroHihi")
    parser.add_argument("--source-backup", type=Path)
    args = parser.parse_args()
    def source(name):
        path = args.source_backup / (name + ".before") if args.source_backup else args.client / "Assets/Scripts" / name
        return path.read_text(encoding="utf-8")
    game = source("GameScr.cs")
    methods = "\n".join(method(game, signature) for signature in [
        "public void doSelectSkill(Skill skill, bool isShortcut)",
        "public bool hasEnoughMp(Skill skill)", "private bool checkSkillValid(Skill skill)"])
    cast = method(source("Char.cs"), "public void setSkillPaint(SkillPaint skillPaint, int sType)")
    guard = cast[cast.index("{") + 1:cast.index("hasSendAttack = false;")]
    harness = HARNESS.replace("/*SELECTION_METHODS*/", methods).replace("/*CAST_GUARD*/", guard)
    compiler = Path("C:/Windows/Microsoft.NET/Framework64/v4.0.30319/csc.exe")
    with tempfile.TemporaryDirectory(prefix="nro-skill-switch-") as folder:
        folder = Path(folder)
        cs, exe, rsp = folder / "Check.cs", folder / "Check.exe", folder / "check.rsp"
        cs.write_text(harness, encoding="utf-8")
        rsp.write_text('/nologo\n/out:"' + str(exe) + '"\n"' + str(cs) + '"', encoding="utf-8")
        subprocess.run([str(compiler), "@" + str(rsp)], check=True)
        subprocess.run([str(exe)], check=True)


if __name__ == "__main__":
    main()
