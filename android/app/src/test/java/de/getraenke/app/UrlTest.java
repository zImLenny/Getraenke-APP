package de.getraenke.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class UrlTest {
    @Test
    public void normalizeUrl() {
        assertEquals("https://x.onrender.com", MainActivity.normalizeUrl(" x.onrender.com/ "));
        assertEquals("https://x.onrender.com", MainActivity.normalizeUrl("https://x.onrender.com"));
        assertEquals("https://x.de/app", MainActivity.normalizeUrl("https://x.de/app/"));
        assertNull(MainActivity.normalizeUrl("http://x.onrender.com"));
        assertNull(MainActivity.normalizeUrl(""));
        assertNull(MainActivity.normalizeUrl("kein host mit leerzeichen"));
    }
}
