// Copy to Assets/Scripts in the Unity client. Pure selectors keep drawing and
// animation tests on the same state/frame contract as the generated resources.
public static class FullBodyAnimation
{
    public static int MountPhase(bool starting, bool flying, bool landing)
    {
        if (landing) return 2;
        if (starting && !flying) return 0;
        return 1;
    }

    public static int MountFrame(int mountPart, int count, int phase, int ticks, int legacyTick)
    {
        if (count <= 0) return 0;
        if (mountPart < 11 || mountPart > 16 || count != 12)
            return legacyTick / 2 % count;
        int frame = ticks / 4;
        if (phase == 1) return 4 + frame % 4;
        if (frame > 3) frame = 3;
        return (phase == 2 ? 8 : 0) + frame;
    }

    public static int MountYOffset(int mountPart, int count)
    {
        if (count != 12) return 0;
        // The native anchor is the rider's feet. Align the staff shaft and ball
        // surface there; creatures already have their saddle/back at this point.
        if (mountPart == 11) return -17;
        if (mountPart == 12) return 31;
        return 0;
    }

    public static bool UsesDwarfActions(int bag, int count)
    {
        return bag >= 125 && bag <= 131 && count == 8;
    }

    public static int BackFrame(int bag, int count, int status, int tick, int legacy)
    {
        if (!UsesDwarfActions(bag, count)) return legacy;
        // The first four frames are idle gestures; the last four are walking.
        if (status == 2) return 4 + tick / 4 % 4;
        if (status == 3 || status == 4 || status == 9 || status == 10) return 3;
        return tick / 7 % 4;
    }
}
