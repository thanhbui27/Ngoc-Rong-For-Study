package nro.server;

import lombok.Getter;
import lombok.Setter;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * @author outcast c-cute hột me 😳
 */
@Setter
@Getter
public class GameConfig {

    private boolean isOpenPrisonPlanet;
    private boolean isOpenSuperMarket;
    private String event;
    private int hirudegarnBottleDropNumerator = 1;
    private int hirudegarnBottleDropDenominator = 10;
    private int kilisAbsorbNumerator = 1;
    private int kilisAbsorbDenominator = 100;

    public GameConfig() {
        load();
    }

    public void load() {
        Properties properties = new Properties();
        try {
            properties.load(new FileInputStream("resources/config/game.properties"));
            properties.forEach((key, value) -> {
                System.out.println("[Gameconfig]: " + key + " : " + value);
            });
            isOpenPrisonPlanet = Boolean.parseBoolean(properties.getProperty("open.prisonplanet"));
            isOpenSuperMarket = Boolean.parseBoolean(properties.getProperty("open.supermarket"));
            event = String.valueOf(properties.getProperty("event"));
            hirudegarnBottleDropNumerator = parsePositiveOrZero(
                    properties.getProperty("disciple2.hirudegarn.bottle.drop.numerator"), 1);
            hirudegarnBottleDropDenominator = Math.max(1, parsePositiveOrZero(
                    properties.getProperty("disciple2.hirudegarn.bottle.drop.denominator"), 10));
            kilisAbsorbNumerator = parsePositiveOrZero(
                    properties.getProperty("disciple2.kilis.absorb.numerator"), 1);
            kilisAbsorbDenominator = Math.max(1, parsePositiveOrZero(
                    properties.getProperty("disciple2.kilis.absorb.denominator"), 100));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static int parsePositiveOrZero(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Math.max(0, Integer.parseInt(raw.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
