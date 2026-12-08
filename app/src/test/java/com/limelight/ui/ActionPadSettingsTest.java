package com.limelight.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ActionPadSettingsTest {
    @Test
    public void nextSlotSkipsEmptySlotsAndWrapsRound() {
        boolean[] used = {false, true, false, true};
        assertEquals(1, ActionPadSettings.nextSlot(0, used));
        assertEquals(3, ActionPadSettings.nextSlot(1, used));
        assertEquals(1, ActionPadSettings.nextSlot(3, used));
    }

    @Test
    public void nextSlotStaysOnTheOnlyUsedSlot() {
        assertEquals(2, ActionPadSettings.nextSlot(2, new boolean[]{false, false, true, false}));
    }

    @Test
    public void nextSlotIsZeroWhenNothingIsSaved() {
        assertEquals(0, ActionPadSettings.nextSlot(1, new boolean[4]));
    }

    @Test
    public void fadeChoicesMatchTheSettingsScreen() throws Exception {
        String xml = new String(Files.readAllBytes(new File("src/main/res/values/action_pad_arrays.xml").toPath()), "UTF-8");
        Matcher block = Pattern.compile("<string-array name=\"action_pad_dim_values\">(.*?)</string-array>", Pattern.DOTALL).matcher(xml);
        org.junit.Assert.assertTrue(block.find());
        Matcher item = Pattern.compile("<item>(.*?)</item>").matcher(block.group(1));
        List<Integer> values = new ArrayList<>();
        while (item.find()) values.add(Integer.parseInt(item.group(1)));
        List<Integer> expected = new ArrayList<>();
        for (int seconds : ActionPadSettings.DIM_SECONDS) expected.add(seconds);
        assertEquals(expected, values);
    }

    @Test
    public void screenSaverChoicesAreOffThenOneTwoAndThreeMinutes() {
        
        int[] s = ActionPadSettings.SAVER_SECONDS;
        assertEquals(4, s.length);
        assertEquals(0, s[0]);
        assertEquals(60, s[1]);
        assertEquals(120, s[2]);
        assertEquals(180, s[3]);
    }

    private static List<String> arrayItems(String name) throws Exception {
        String xml = new String(Files.readAllBytes(new File("src/main/res/values/action_pad_arrays.xml").toPath()), "UTF-8");
        Matcher block = Pattern.compile("<string-array name=\"" + name + "\">(.*?)</string-array>", Pattern.DOTALL).matcher(xml);
        org.junit.Assert.assertTrue(name, block.find());
        Matcher item = Pattern.compile("<item>(.*?)</item>").matcher(block.group(1));
        List<String> out = new ArrayList<>();
        while (item.find()) out.add(item.group(1));
        return out;
    }

    @Test
    public void tabChoicesMatchTheTabsOnThePad() throws Exception {
        assertEquals(ActionPadKeyMap.tabIds(), arrayItems("action_pad_tab_values"));
        List<String> names = new ArrayList<>();
        for (String id : ActionPadKeyMap.tabIds()) names.add(ActionPadKeyMap.tabTitle(id));
        assertEquals(names, arrayItems("action_pad_tab_names"));
        assertEquals(new ArrayList<>(ActionPadSettings.defaultTabs()), arrayItems("action_pad_tab_defaults"));
    }

    @Test
    public void everyTabButFKeysAndPaddlesIsOnByDefault() {
        List<String> expected = new ArrayList<>(ActionPadKeyMap.tabIds());
        expected.remove("fkeys");
        expected.remove("paddles");
        assertEquals(expected, new ArrayList<>(ActionPadSettings.defaultTabs()));
    }

    @Test
    public void saverStylesAreBlackLogoClockEmbersAndUnknownMeansBlack() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (String[] style : ActionPadSettings.SAVER_STYLES) ids.add(style[0]);
        assertEquals(java.util.Arrays.asList("black", "logo", "clock", "embers"), ids);
        assertEquals("clock", ActionPadSettings.saverStyleOf("clock"));
        assertEquals("black", ActionPadSettings.saverStyleOf("nonsense"));
        assertEquals("black", ActionPadSettings.saverStyleOf(null));
    }

    @Test
    public void paddlesAndFKeysAreOffUntilTurnedOn() {
        java.util.Set<String> defaults = ActionPadSettings.defaultTabs();
        assertTrue(!defaults.contains("paddles") && !defaults.contains("fkeys"));
        assertTrue(defaults.contains("interface") && defaults.contains("keyboard"));
        assertTrue(ActionPadKeyMap.tabIds().contains("paddles"));
    }
}
