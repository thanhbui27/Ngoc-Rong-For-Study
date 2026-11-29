package nro.services;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import nro.services.LuckyGiftRewards.Bonus;
import nro.services.LuckyGiftRewards.Kind;
import nro.services.LuckyGiftRewards.Namespace;
import nro.services.LuckyGiftRewards.Reward;

public final class MysteryGiftRewards {
    private MysteryGiftRewards() { }

    public static int icon(int id) {
        return switch (id) {
            case 1595 -> 13215;
            case 1587 -> 13209;
            case 1743 -> 14378;
            case 1745 -> 14380;
            case 1553 -> 12898;
            case 1693 -> 13992;
            case 2020 -> 16976;
            case 1697 -> 14047;
            default -> -1;
        };
    }

    public static Reward roll(Kind kind, RandomGenerator random) {
        return roll(kind, random.nextInt(10_000), random);
    }

    static Reward roll(Kind kind, int bucket, RandomGenerator random) {
        if (bucket < 0 || bucket >= 10_000) throw new IllegalArgumentException("Invalid mystery roll");
        int permanent, costumeChance, tier;
        switch (kind) {
            case GOKU_NORMAL, CADIC_NORMAL -> { permanent = 100; costumeChance = 3000; tier = 0; }
            case VIP -> { permanent = 50; costumeChance = 4500; tier = 1; }
            case BLACK -> { permanent = 100; costumeChance = 7000; tier = 2; }
            default -> throw new IllegalArgumentException("Not a mystery bag");
        }
        if (bucket >= costumeChance) return material(tier, random);
        int id = switch (kind) {
            case GOKU_NORMAL -> random.nextBoolean() ? 1595 : 1587;
            case CADIC_NORMAL -> random.nextBoolean() ? 1743 : 1745;
            case VIP -> random.nextBoolean() ? 1553 : 1693;
            default -> 2020;
        };
        return costume(id, bucket >= permanent, random);
    }

    static Reward costume(int id, boolean timed, RandomGenerator random) {
        int low, high, hpLow, hpHigh, critLow = 0, critHigh = 0;
        switch (id) {
            case 1595 -> { low = 20; high = 22; hpLow = 20; hpHigh = 22; critLow = 8; critHigh = 10; }
            case 1587 -> { low = 24; high = 26; hpLow = 24; hpHigh = 26; critLow = 10; critHigh = 12; }
            case 1743 -> { low = 20; high = 22; hpLow = 28; hpHigh = 30; }
            case 1745 -> { low = 24; high = 26; hpLow = 34; hpHigh = 36; }
            case 1553 -> { low = 30; high = 34; hpLow = 30; hpHigh = 34; critLow = 15; critHigh = 18; }
            case 1693 -> { low = 30; high = 34; hpLow = 42; hpHigh = 46; }
            case 2020 -> { low = 40; high = 44; hpLow = 40; hpHigh = 44; critLow = 20; critHigh = 24; }
            default -> throw new IllegalArgumentException("Unknown mystery costume");
        }
        List<Bonus> options = new ArrayList<>();
        options.add(new Bonus(50, random.nextInt(low, high + 1)));
        options.add(new Bonus(77, random.nextInt(hpLow, hpHigh + 1)));
        options.add(new Bonus(103, random.nextInt(low, high + 1)));
        if (critHigh > 0) options.add(new Bonus(5, random.nextInt(critLow, critHigh + 1)));
        if (id == 1553 || id == 2020) options.add(new Bonus(0, random.nextInt(10_000, 25_001)));
        if (id == 1693 || id == 2020) options.add(new Bonus(22, random.nextInt(200, 501)));
        options.add(new Bonus(30, 0));
        if (timed) options.add(new Bonus(93, 15));
        return new Reward(id, Namespace.CURRENT, 1, options);
    }

    private static Reward material(int tier, RandomGenerator random) {
        int family = random.nextInt(100);
        int id, quantity;
        if (family < 40) {
            id = 1066 + random.nextInt(5);
            quantity = switch (tier) { case 0 -> random.nextInt(10, 21); case 1 -> random.nextInt(20, 51); default -> random.nextInt(50, 101); };
        } else if (family < 60) {
            id = 220 + random.nextInt(5); quantity = random.nextInt(3 + tier * 3, 9 + tier * 6);
        } else if (family < 80) {
            id = 441 + random.nextInt(7); quantity = random.nextInt(1 + tier, 4 + tier * 2);
        } else if (family < 88) {
            id = 1074 + random.nextInt(5); quantity = tier + 1;
        } else if (family < 96) {
            id = 1079 + random.nextInt(5); quantity = tier + 1;
        } else {
            id = 987; quantity = tier + 1;
        }
        return new Reward(id, Namespace.LEGACY, quantity, List.of());
    }
}
