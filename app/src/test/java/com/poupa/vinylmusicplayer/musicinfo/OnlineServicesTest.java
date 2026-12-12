package com.poupa.vinylmusicplayer.musicinfo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Switches of the online services (PB-041) */
public class OnlineServicesTest {
    @Test
    public void aRequestNeedsTheSwitchAndTheNetwork() {
        assertTrue(OnlineServices.isAllowed(true, true));
        assertFalse(OnlineServices.isAllowed(true, false));
        assertFalse(OnlineServices.isAllowed(false, true));
        assertFalse(OnlineServices.isAllowed(false, false));
    }

    /** Every service has its switch in the settings, with the same key and on by default, and no switch is left over */
    @Test
    public void everyServiceHasItsSwitch() throws IOException {
        final String xml = new String(Files.readAllBytes(Paths.get("src/main/res/xml/pref_online_services.xml")), StandardCharsets.UTF_8);
        final Matcher matcher = Pattern.compile("AccentSwitchPreference\\s+[^>]*?android:defaultValue=\"(\\w+)\"\\s+android:key=\"(\\w+)\"").matcher(xml);
        final List<String> switches = new ArrayList<>();
        while (matcher.find()) {
            assertEquals("default of " + matcher.group(2), "true", matcher.group(1));
            switches.add(matcher.group(2));
        }
        final List<String> services = new ArrayList<>();
        for (final OnlineServices.Service service : OnlineServices.Service.values()) {services.add(service.preferenceKey);}
        assertEquals(services, switches);
    }
}
