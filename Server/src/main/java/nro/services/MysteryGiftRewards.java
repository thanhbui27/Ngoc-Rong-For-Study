package nro.services;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import nro.consts.ConstItem;
import nro.services.LuckyGiftRewards.Bonus;
import nro.services.LuckyGiftRewards.Kind;
import nro.services.LuckyGiftRewards.Namespace;
import nro.services.LuckyGiftRewards.Reward;

public final class MysteryGiftRewards {
    private static final int[][] BUFF_ITEMS = {
        {ConstItem.CUONG_NO, ConstItem.BO_HUYET, ConstItem.BO_KHI, ConstItem.AN_DANH},
        {ConstItem.CUONG_NO_2, ConstItem.BO_HUYET_2, ConstItem.BO_KHI_2, ConstItem.AN_DANH_2}
    };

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
        int permanent, costumeChance;
        switch (kind) {
            case GOKU_NORMAL, CADIC_NORMAL -> { permanent = 20; costumeChance = 1000; }
            case GOKU_VIP, CADIC_VIP -> { permanent = 10; costumeChance = 1500; }
            case BLACK -> { permanent = 20; costumeChance = 2000; }
            default -> throw new IllegalArgumentException("Not a mystery bag");
        }
        if (bucket >= costumeChance) return material(kind, random);
        int id = switch (kind) {
            case GOKU_NORMAL -> random.nextBoolean() ? 1595 : 1587;
            case CADIC_NORMAL -> random.nextBoolean() ? 1743 : 1745;
            case GOKU_VIP -> 1553;
            case CADIC_VIP -> 1693;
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

    // Shared by Santa's flower and mystery bags; only Black awards level-two buffs.
    static Reward material(Kind kind, RandomGenerator random) {
        int tier = switch (kind) {
            case GOKU_NORMAL, CADIC_NORMAL -> 0;
            case FLOWER, GOKU_VIP, CADIC_VIP -> 1;
            case BLACK -> 2;
            default -> throw new IllegalArgumentException("Gift has no material rewards");
        };
        int family = random.nextInt(100);
        int id, quantity = 1;
        if (family < 35) {
            id = 1066 + random.nextInt(5);
            quantity = switch (tier) { case 0 -> random.nextInt(1, 4); case 1 -> random.nextInt(2, 6); default -> random.nextInt(5, 11); };
        } else if (family < 50) {
            id = 220 + random.nextInt(5); quantity = random.nextInt(1, tier + 2);
        } else if (family < 60) {
            id = 441 + random.nextInt(7);
        } else if (family < 64) {
            id = 1074 + random.nextInt(5);
        } else if (family < 68) {
            id = 1079 + random.nextInt(5);
        } else if (family < 70) {
            id = ConstItem.DA_BAO_VE;
        } else if (family < 80) {
            id = ConstItem.MANH_DA_VUN; quantity = random.nextInt(1, 4);
        } else {
            int[] buffs = BUFF_ITEMS[kind == Kind.BLACK ? 1 : 0];
            id = buffs[random.nextInt(buffs.length)];
        }
        return new Reward(id, Namespace.LEGACY, quantity, List.of());
    }
}
