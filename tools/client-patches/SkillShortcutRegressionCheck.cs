#if UNITY_EDITOR
using System;
using System.IO;
using System.Reflection;
using System.Runtime.Serialization;
using UnityEditor;
using UnityEngine;

public static class SkillShortcutRegressionCheck
{
    private sealed class CaptureSession : ISession
    {
        public sbyte[] saved;
        public int sends;
        public bool isConnected() { return true; }
        public void setHandler(IMessageHandler handler) { }
        public void connect(string host, int port) { }
        public void close() { }
        public void sendMessage(Message message)
        {
            if (message.command != -113) throw new InvalidOperationException("Unexpected command");
            saved = message.getData(); sends++;
        }
    }

    [MenuItem("Tools/NRO/Check skill shortcut persistence")]
    public static void Run()
    {
        FieldInfo sessionField = typeof(Service).GetField("session", BindingFlags.Instance | BindingFlags.NonPublic);
        FieldInfo actorField = typeof(Char).GetField("myChar", BindingFlags.Static | BindingFlags.NonPublic | BindingFlags.Public);
        Service service = Service.gI();
        object oldSession = sessionField.GetValue(service), oldActor = actorField.GetValue(null);
        Skill[] oldKeys = GameScr.keySkill, oldScreen = GameScr.onScreenSkill;
        var capture = new CaptureSession();
        int checks = 0;
        Action<bool> require = value => { if (!value) throw new InvalidOperationException("Skill shortcut regression"); checks++; };
        try
        {
            sessionField.SetValue(service, capture);
            var actor = (Char)FormatterServices.GetUninitializedObject(typeof(Char));
            actor.vSkillFight = new MyVector(); actorField.SetValue(null, actor);
            var game = (GameScr)FormatterServices.GetUninitializedObject(typeof(GameScr));
            var skill = new Skill { template = new SkillTemplate { id = 6 }, skillId = 42 };
            actor.vSkillFight.addElement(skill);
            for (int slot = 0; slot < 10; slot++)
            {
                GameScr.keySkill = new Skill[10]; GameScr.onScreenSkill = new Skill[10];
                GameScr.keySkill[(slot + 1) % 10] = skill;
                int before = capture.sends;
                game.actionPerform(11121, new object[] {skill, slot.ToString()});
                require(capture.sends == before + 1 && capture.saved.Length == 10);
                for (int i = 0; i < 10; i++) require(capture.saved[i] == (i == slot ? 6 : -1));
                // The server echoes this saved layout again at the next login.
                GameScr.keySkill = new Skill[10];
                game.onKSkill(capture.saved); game.onOSkill(capture.saved);
                require(GameScr.keySkill[slot] == skill && GameScr.onScreenSkill[slot] == skill);
            }
            game.actionPerform(11120, new object[] {skill, "0"});
            require(capture.saved[0] == 6 && capture.saved[9] == -1);
            GameScr.keySkill = new Skill[10]; game.onKSkill(capture.saved);
            require(GameScr.keySkill[0] == skill && GameScr.keySkill[9] == null);
            string path = Path.Combine(Path.GetTempPath(), "nro-skill-shortcut-check.json");
            File.WriteAllText(path, "{\"passed\":true,\"checks\":" + checks + "}");
            Debug.Log("NRO_SKILL_SHORTCUT_CHECK_PASSED " + checks);
        }
        finally
        {
            sessionField.SetValue(service, oldSession); actorField.SetValue(null, oldActor);
            GameScr.keySkill = oldKeys; GameScr.onScreenSkill = oldScreen;
        }
    }
}
#endif
