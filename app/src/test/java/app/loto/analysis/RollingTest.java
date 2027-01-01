package app.loto.analysis;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** What a place shows on its way from one digit to another ({@link Rolling}). */
public class RollingTest {
    private static String cells(char a, char b, boolean down, int most) {
        return new String(Rolling.cells(a, b, down, most)).replace('\0', '_');
    }

    @Test
    public void passesTheLastDigitsBeforeTheNewOne() {
        assertEquals("2345", cells('2', '5', false, 4));
        assertEquals("167", cells('1', '7', false, 1)); // no more than it may
        assertEquals("89012", cells('8', '2', false, 4)); // over nine
        assertEquals("5432", cells('5', '2', true, 4)); // falling, the other way
        assertEquals("1098", cells('1', '8', true, 4));
    }

    @Test
    public void staysStillOrComesInFromNothing() {
        assertEquals("7", cells('7', '7', false, 4));
        assertEquals("_2345", cells('\0', '5', false, 3));
        assertEquals("_,", cells('\0', ',', false, 4)); // what isn't a digit passes nothing
        assertEquals("4_", cells('4', '\0', true, 4)); // a place the new figure hasn't
        assertEquals(".3", cells('.', '3', false, 0));
    }

    @Test
    public void everyPlaceSettlesByTheEndTheLastOneAhead() {
        for (int k = 0; k < 12; k++) {
            assertEquals(0, Rolling.turn(k, 12, 0, 600), 0);
            assertEquals(1, Rolling.turn(k, 12, 600, 600), 1e-6);
            if (k > 0) org.junit.Assert.assertTrue(Rolling.turn(k, 12, 200, 600) < Rolling.turn(k - 1, 12, 200, 600));
        }
    }
}
