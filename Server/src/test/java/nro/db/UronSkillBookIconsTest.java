package nro.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class UronSkillBookIconsTest {
    @Test public void everySkillBookInTheSeedHasAnIconAtAllFourZooms() throws Exception {
        String seed = Files.readString(Path.of("../ngocrong-clean.sql"));
        var books = java.util.regex.Pattern.compile(
                "(?m)^\\((\\d+), 7, \\d+, '([^']*)', '[^']*', (\\d+), -1, \\d+, \\d+\\)").matcher(seed);
        int count = 0;
        while (books.find()) {
            int icon = Integer.parseInt(books.group(3));
            for (int zoom=1;zoom<=4;zoom++) {
                var image = javax.imageio.ImageIO.read(Path.of("resources/normal/image/"+zoom+"/icon/"+icon+".png").toFile());
                assertNotNull(books.group(2)+" missing at zoom "+zoom,image);
                assertTrue(image.getWidth()>0 && image.getHeight()>0);
            }
            count++;
        }
        assertEquals(169,count);
    }

    @SuppressWarnings("unchecked")
    @Test public void allSevenLevelsUseTheMatchingSkillIconAfterItemIdRemapping() throws Exception {
        String script = Files.readString(Path.of("../db/migrations/V65__align_uron_skill_book_icons.sql"));
        var parser = MigrationRunner.class.getDeclaredMethod("splitStatements", String.class);
        parser.setAccessible(true);
        List<String> statements = (List<String>) parser.invoke(null, script);
        try (var con = DriverManager.getConnection("jdbc:h2:mem:uron_icons;MODE=MySQL"); var sql = con.createStatement()) {
            sql.execute("CREATE TABLE item_template(id INT PRIMARY KEY,TYPE INT,NAME VARCHAR(100),icon_id INT)");
            sql.execute("CREATE TABLE admin_editor_state(id INT PRIMARY KEY,data_version INT,item_version INT)");
            sql.execute("INSERT INTO admin_editor_state VALUES(1,120,120)");
            String[] names = {"Thái Dương Hạ San", "Tái tạo năng lượng", "Quả cầu Kênh Khi"};
            int[] icons = {717,720,711};
            for (int group=0;group<3;group++) for (int level=1;level<=7;level++) {
                // Runtime IDs deliberately differ from the old 115/129/307 ranges.
                sql.execute("INSERT INTO item_template VALUES("+(4000+group*10+level)+",7,'"+names[group]+" lv"+level+"',658)");
            }
            sql.execute("INSERT INTO item_template VALUES(115,5,'Thái Dương Hạ San lv1',777),(307,7,'Kaioken lv1',716)");
            for (String statement:statements) sql.execute(statement);
            for (int group=0;group<3;group++) for (int level=1;level<=7;level++) {
                try(var rows=sql.executeQuery("SELECT NAME,icon_id FROM item_template WHERE id="+(4000+group*10+level))) {
                    assertTrue(rows.next()); assertEquals(names[group]+" lv"+level,rows.getString(1));
                    assertEquals(icons[group],rows.getInt(2));
                }
            }
            try(var rows=sql.executeQuery("SELECT icon_id FROM item_template WHERE id IN(115,307) ORDER BY id")) {
                assertTrue(rows.next()); assertEquals(777,rows.getInt(1));
                assertTrue(rows.next()); assertEquals(716,rows.getInt(1));
            }
            try(var rows=sql.executeQuery("SELECT data_version,item_version FROM admin_editor_state")) {
                assertTrue(rows.next()); assertEquals(1,rows.getInt(1)); assertEquals(1,rows.getInt(2));
            }
            for(int zoom=1;zoom<=4;zoom++) for(int icon:icons)
                assertTrue(Files.isRegularFile(Path.of("resources/normal/image/"+zoom+"/icon/"+icon+".png")));
        }
    }
}
