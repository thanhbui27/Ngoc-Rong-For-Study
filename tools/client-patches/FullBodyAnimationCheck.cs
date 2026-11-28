#if UNITY_EDITOR
using System;
using System.IO;
using UnityEditor;

[InitializeOnLoad]
public static class FullBodyAnimationCheck
{
    static FullBodyAnimationCheck() { EditorApplication.delayCall += Run; }

    [MenuItem("Tools/NRO/Check full body animation states")]
    public static void Run()
    {
        int checks = 0;
        Action<bool> require = condition => {
            if (!condition) throw new InvalidOperationException("Full body animation state regression");
            checks++;
        };
        require(FullBodyAnimation.MountPhase(true, false, false) == 0);
        require(FullBodyAnimation.MountPhase(true, true, false) == 1);
        require(FullBodyAnimation.MountPhase(false, false, true) == 2);
        for (int part = 11; part <= 16; part++)
        {
            require(FullBodyAnimation.MountFrame(part, 12, 0, 0, 99) == 0);
            require(FullBodyAnimation.MountFrame(part, 12, 0, 50, 99) == 3);
            require(FullBodyAnimation.MountFrame(part, 12, 1, 0, 99) == 4);
            require(FullBodyAnimation.MountFrame(part, 12, 1, 20, 99) == 5);
            require(FullBodyAnimation.MountFrame(part, 12, 2, 0, 99) == 8);
            require(FullBodyAnimation.MountFrame(part, 12, 2, 50, 99) == 11);
        }
        require(FullBodyAnimation.MountYOffset(11, 12) == -17);
        require(FullBodyAnimation.MountYOffset(12, 12) == 31);
        require(FullBodyAnimation.MountYOffset(16, 12) == 0);
        require(FullBodyAnimation.MountYOffset(66, 12) == 0);
        require(FullBodyAnimation.MountYOffset(11, 8) == 0);
        require(FullBodyAnimation.MountFrame(66, 8, 0, 0, 14) == 7);
        require(FullBodyAnimation.MountFrame(11, 1, 2, 99, 99) == 0);
        require(FullBodyAnimation.BackFrame(128, 8, 1, 0, 7) == 0);
        require(FullBodyAnimation.BackFrame(128, 8, 2, 0, 0) == 4);
        require(FullBodyAnimation.BackFrame(128, 8, 3, 0, 0) == 3);
        require(FullBodyAnimation.BackFrame(69, 11, 2, 0, 6) == 6);
        require(FullBodyAnimation.UsesDwarfActions(125, 8));
        require(!FullBodyAnimation.UsesDwarfActions(124, 8));
        require(!FullBodyAnimation.UsesDwarfActions(125, 1));
        require(FullBodyAnimation.BackFrame(128, 8, 2, 4, 0) == 5);
        require(FullBodyAnimation.BackFrame(128, 8, 2, 8, 0) == 6);
        require(FullBodyAnimation.BackFrame(128, 8, 2, 12, 0) == 7);
        string folder = Path.Combine(Path.GetTempPath(), "nro-animation-recovery");
        Directory.CreateDirectory(folder);
        File.WriteAllText(Path.Combine(folder, "full-body-state-check.json"),
            "{\"passed\":true,\"checks\":" + checks + "}");
    }
}
#endif
