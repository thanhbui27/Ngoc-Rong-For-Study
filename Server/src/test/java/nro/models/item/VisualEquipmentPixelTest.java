package nro.models.item;

import java.awt.image.BufferedImage;
import org.junit.Test;
import static org.junit.Assert.*;

public class VisualEquipmentPixelTest {
    @Test public void transparentFilesAreNotArtworkRegardlessOfSize() {
        assertFalse(VisualEquipment.hasVisiblePixels(null));
        assertFalse(VisualEquipment.hasVisiblePixels(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB)));
        assertFalse(VisualEquipment.hasVisiblePixels(new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB)));
    }

    @Test public void artworkAtTheLastPixelIsStillVisible() {
        BufferedImage image = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(79, 79, 0x01ffffff);
        assertTrue(VisualEquipment.hasVisiblePixels(image));
        assertFalse(VisualEquipment.hasVisiblePixels(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB)));
        assertTrue(VisualEquipment.hasVisiblePixels(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB)));
    }
}
