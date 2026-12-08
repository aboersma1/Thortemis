package com.limelight.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class ActionPadKeyMapTest {

    private static ActionPadKeyMap.Slot find(String label) {
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            for (ActionPadKeyMap.Slot slot : page.slots) {
                if (slot.label.equals(label)) return slot;
            }
        }
        for (ActionPadKeyMap.Slot slot : ActionPadKeyMap.NUMBERS) {
            if (slot.label.equals(label)) return slot;
        }
        return null;
    }

    @Test
    public void numberBlockIsActionBarOne() {
        assertEquals(12, ActionPadKeyMap.NUMBERS.size());
        assertEquals('1', ActionPadKeyMap.NUMBERS.get(0).vk);
        assertEquals('9', ActionPadKeyMap.NUMBERS.get(8).vk);
        assertEquals('0', ActionPadKeyMap.NUMBERS.get(9).vk);
        assertEquals(ActionPadKeyMap.VK_OEM_MINUS, ActionPadKeyMap.NUMBERS.get(10).vk);
        assertEquals(ActionPadKeyMap.VK_OEM_PLUS, ActionPadKeyMap.NUMBERS.get(11).vk);
    }

    @Test
    public void numberButtonsTakeArmedModifiersAndPageButtonsDoNot() {
        for (ActionPadKeyMap.Slot slot : ActionPadKeyMap.NUMBERS) {
            assertTrue(slot.label, !slot.isolated);
            assertEquals(slot.label, 0, slot.mods.length);
        }
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            for (ActionPadKeyMap.Slot slot : page.slots) {
                assertTrue(slot.label, slot.isolated);
            }
        }
    }

    @Test
    public void pagesFitAndLabelsAreUnique() {
        Set<String> labels = new HashSet<>();
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            assertTrue(page.title, page.slots.size() <= (page.fullWidth ? ActionPadKeyMap.MAX_FULL_PAGE : ActionPadKeyMap.MAX_PAGE));
            for (ActionPadKeyMap.Slot slot : page.slots) {
                assertTrue("duplicate label " + slot.label, labels.add(slot.label));
            }
        }
    }

    @Test
    public void comboButtonsCarryTheirModifiers() {
        ActionPadKeyMap.Slot prev = find("Previous enemy");
        assertNotNull(prev);
        assertEquals(ActionPadKeyMap.VK_TAB, prev.vk);
        assertEquals(1, prev.mods.length);
        assertEquals(ActionPadKeyMap.VK_LSHIFT, prev.mods[0]);

        ActionPadKeyMap.Slot hideUi = find("Hide UI");
        assertNotNull(hideUi);
        assertEquals('Z', hideUi.vk);
        assertEquals(ActionPadKeyMap.VK_LMENU, hideUi.mods[0]);
    }

    @Test
    public void utilityKeysMatchWindowsVirtualKeyCodes() {
        assertEquals(0x90, find("Auto-run").vk);       // Num Lock
        assertEquals(0x6F, find("Walk / run").vk);     // Numpad /
        assertEquals(0x2C, find("Screenshot").vk);     // Print Screen
        assertEquals(0x21, find("Chat page up").vk);   // Page Up
        assertEquals(0x22, find("Chat page down").vk); // Page Down
        assertEquals(0x70, find("Self").vk);           // F1
        assertEquals(0x74, find("Party 4").vk);        // F5
    }

    @Test
    public void modifierFlagsMatchTheStreamProtocol() {
        // Same values as KeyboardPacket.MODIFIER_SHIFT, _CTRL and _ALT.
        assertEquals(0x01, ActionPadKeyMap.modifierFlag(ActionPadKeyMap.VK_LSHIFT));
        assertEquals(0x02, ActionPadKeyMap.modifierFlag(ActionPadKeyMap.VK_LCONTROL));
        assertEquals(0x04, ActionPadKeyMap.modifierFlag(ActionPadKeyMap.VK_LMENU));
        assertEquals(0, ActionPadKeyMap.modifierFlag('A'));
    }

    @Test
    public void fKeyPageHasF1ToF12() {
        ActionPadKeyMap.Page page = null;
        for (ActionPadKeyMap.Page p : ActionPadKeyMap.PAGES) if (p.title.equals("F-Keys")) page = p;
        assertNotNull(page);
        assertEquals(12, page.slots.size());
        assertEquals("F1", page.slots.get(0).label);
        assertEquals(0x70, page.slots.get(0).vk);
        assertEquals("F12", page.slots.get(11).label);
        assertEquals(0x7B, page.slots.get(11).vk);
    }

    @Test
    public void macroTypesEnterTextEnter() {
        int[] keys = ActionPadKeyMap.macroKeys("/sit");
        assertEquals(6, keys.length);
        assertEquals(0x0D, keys[0]);
        assertEquals(0xBF, keys[1]);
        assertEquals('S', keys[2]);
        assertEquals('I', keys[3]);
        assertEquals('T', keys[4]);
        assertEquals(0x0D, keys[5]);
    }

    @Test
    public void everyChatMacroIsTypeable() {
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            for (ActionPadKeyMap.Slot slot : page.slots) {
                if (slot.macro != null) {
                    assertTrue(slot.label, slot.isolated);
                    assertEquals(slot.macro.length() + 2, ActionPadKeyMap.macroKeys(slot.macro).length);
                }
            }
        }
    }

    @Test
    public void macroTypesCapitalsAndPunctuationWithShift() {
        int[] keys = ActionPadKeyMap.macroKeys("Hi!");
        assertEquals(5, keys.length);
        assertEquals('H' | ActionPadKeyMap.MACRO_SHIFT, keys[1]);
        assertEquals('I', keys[2]);
        assertEquals('1' | ActionPadKeyMap.MACRO_SHIFT, keys[3]);
        assertEquals(0xBC, ActionPadKeyMap.macroKeys(",")[1]);
        assertEquals(0xBF | ActionPadKeyMap.MACRO_SHIFT, ActionPadKeyMap.macroKeys("?")[1]);
    }

    @Test(expected = IllegalArgumentException.class)
    public void macroRejectsCharactersThePadKeyboardCannotType() {
        ActionPadKeyMap.macroKeys("caf\u00e9");
    }

    @Test
    public void canTypeChecksCharactersAndLength() {
        assertTrue(ActionPadKeyMap.canType("/p Thanks, see you!"));
        assertTrue(!ActionPadKeyMap.canType(""));
        assertTrue(!ActionPadKeyMap.canType(null));
        assertTrue(!ActionPadKeyMap.canType("~"));
        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i <= ActionPadKeyMap.MAX_MACRO; i++) tooLong.append('a');
        assertTrue(!ActionPadKeyMap.canType(tooLong.toString()));
        assertTrue(ActionPadKeyMap.canType(tooLong.substring(1)));
    }

    @Test
    public void repliesPageIsFullScreenMacros() {
        ActionPadKeyMap.Page replies = null;
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) if (page.id.equals(ActionPadKeyMap.REPLIES_TAB_ID)) replies = page;
        assertTrue(replies != null);
        assertTrue(replies.fullWidth);
        assertEquals(24, replies.slots.size());
        for (ActionPadKeyMap.Slot slot : replies.slots) assertTrue(slot.label, slot.macro != null && ActionPadKeyMap.canType(slot.macro));
    }

    @Test
    public void chatPageIsTwoEqualColumnsWithChannelsOnTheLeft() {
        ActionPadKeyMap.Page chat = null;
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) if (page.id.equals("chat")) chat = page;
        assertEquals(14, chat.slots.size());
        String[] left = {"Open chat", "Reply", "Party chat", "Guild chat", "Raid chat", "Say", "Yell"};
        for (int i = 0; i < left.length; i++) assertEquals(left[i], chat.slots.get(i).id);
        for (int i = 0; i < left.length; i++) assertTrue(chat.slots.get(i).opensKeyboard);
    }

    @Test
    public void channelButtonsTypeTheirPrefixAndLeaveTheBoxOpen() {
        for (String id : new String[]{"Party chat", "Guild chat", "Raid chat", "Say", "Yell"}) {
            ActionPadKeyMap.Slot slot = find(id);
            assertTrue(id, slot.opensKeyboard && slot.macro != null && slot.macro.startsWith("/") && slot.macro.endsWith(" "));
            int[] keys = ActionPadKeyMap.macroKeys(slot.macro, false);
            assertEquals(slot.macro.length() + 1, keys.length);
            assertEquals(0x0D, keys[0]);
            assertTrue(keys[keys.length - 1] != 0x0D);
        }
        assertEquals("/p ", find("Party chat").macro);
        assertEquals("/g ", find("Guild chat").macro);
        assertEquals("/raid ", find("Raid chat").macro);
        assertEquals("/s ", find("Say").macro);
        assertEquals("/y ", find("Yell").macro);
    }

    @Test
    public void repliesStartWithHelloAndGoodbye() {
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            if (page.id.equals(ActionPadKeyMap.REPLIES_TAB_ID)) {
                assertEquals("Hello", page.slots.get(0).id);
                assertEquals("Goodbye", page.slots.get(1).id);
            }
        }
    }

    @Test
    public void pagesFitTheirLayout() {
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            assertTrue(page.id, page.slots.size() <= (page.fullWidth ? ActionPadKeyMap.MAX_FULL_PAGE : ActionPadKeyMap.MAX_PAGE));
        }
    }

    @Test
    public void everyButtonIdIsUniqueAcrossPages() {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            for (ActionPadKeyMap.Slot slot : page.slots) assertTrue(slot.id, seen.add(slot.id));
        }
        for (ActionPadKeyMap.Slot slot : ActionPadKeyMap.NUMBERS) assertTrue(slot.id, seen.add(slot.id));
        for (ActionPadKeyMap.Slot slot : ActionPadKeyMap.EXTRAS) assertTrue(slot.id, seen.add(slot.id));
    }

    @Test
    public void everyTabHasATitle() {
        for (String id : ActionPadKeyMap.tabIds()) assertTrue(id, !ActionPadKeyMap.tabTitle(id).isEmpty());
        assertEquals("Replies", ActionPadKeyMap.tabTitle("replies"));
    }

    @Test
    public void toggledTabsTurnsOneOffOrOnInDisplayOrder() {
        java.util.Set<String> shown = new java.util.LinkedHashSet<>(ActionPadKeyMap.tabIds());
        java.util.Set<String> without = ActionPadKeyMap.toggledTabs(shown, "chat");
        assertTrue(!without.contains("chat") && without.size() == shown.size() - 1);
        assertEquals(shown, ActionPadKeyMap.toggledTabs(without, "chat"));
        // Turning a tab on puts it back where it belongs, not at the end.
        assertEquals(new java.util.ArrayList<>(shown), new java.util.ArrayList<>(ActionPadKeyMap.toggledTabs(without, "chat")));
    }

    @Test
    public void theLastTabCannotBeTurnedOff() {
        java.util.Set<String> one = new java.util.LinkedHashSet<>(java.util.Collections.singleton("mouse"));
        assertEquals(one, ActionPadKeyMap.toggledTabs(one, "mouse"));
    }

    @Test
    public void extraButtonsAreF8ToF12ThenShiftF8ToF12() {
        assertEquals(10, ActionPadKeyMap.EXTRAS.size());
        assertEquals(0x77, ActionPadKeyMap.EXTRAS.get(0).vk);   // F8
        assertEquals(0x7B, ActionPadKeyMap.EXTRAS.get(4).vk);   // F12
        assertEquals(0, ActionPadKeyMap.EXTRAS.get(4).mods.length);
        assertEquals(0x77, ActionPadKeyMap.EXTRAS.get(5).vk);
        assertEquals(ActionPadKeyMap.VK_LSHIFT, ActionPadKeyMap.EXTRAS.get(5).mods[0]);
    }

    @Test
    public void typingKeyboardCoversTheUsKeysWithoutDuplicates() {
        Set<Integer> seen = new HashSet<>();
        int keys = 0;
        for (String[] row : ActionPadKeyMap.TYPING_ROWS) {
            for (String pair : row) {
                assertEquals(pair, 2, pair.length());
                assertTrue("duplicate key " + pair, seen.add(ActionPadKeyMap.vkOf(pair.charAt(0))));
                keys++;
            }
        }
        assertEquals(12 + 12 + 11 + 10, keys);
        assertEquals(0xBD, ActionPadKeyMap.vkOf('-'));
        assertEquals(0xDE, ActionPadKeyMap.vkOf('\''));
        assertEquals('Q', ActionPadKeyMap.vkOf('q'));
    }

    @Test
    public void remapListHasNoDuplicateKeysAndNamesThem() {
        Set<Integer> seen = new HashSet<>();
        for (ActionPadKeyMap.KeyDef key : ActionPadKeyMap.KEYS) {
            assertTrue("duplicate key code for " + key.label, seen.add(key.vk));
            assertEquals(key.label, ActionPadKeyMap.labelFor(key.vk));
        }
        assertEquals("Shift", ActionPadKeyMap.labelFor(ActionPadKeyMap.VK_LSHIFT));
        assertEquals("0xFE", ActionPadKeyMap.labelFor(0xFE));
        // Every default button can be shown by name in the remap screen.
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            for (ActionPadKeyMap.Slot slot : page.slots) {
                if (slot.macro == null) assertTrue(slot.label, !ActionPadKeyMap.labelFor(slot.vk).startsWith("0x"));
            }
        }
    }

    @Test
    public void modifierMasksRoundTrip() {
        for (int mask = 0; mask < 8; mask++) {
            assertEquals(mask, ActionPadKeyMap.maskOf(ActionPadKeyMap.modsFromMask(mask)));
        }
        assertEquals(2, ActionPadKeyMap.modsFromMask(5).length);
    }

    @Test
    public void chatButtonsOpenTheKeyboardAndMacrosDoNot() {
        assertTrue(find("Open chat").opensKeyboard);
        assertTrue(find("Slash command").opensKeyboard);
        assertTrue(find("Reply").opensKeyboard);
        assertTrue(find("Dance").macro != null && !find("Dance").opensKeyboard);
    }

    @Test
    public void typingKeysTypeWordsWithoutEnter() {
        int[] keys = ActionPadKeyMap.typingKeys("don't ");
        assertEquals(6, keys.length);
        assertEquals('D', keys[0]);
        assertEquals(0xDE, keys[3]);
        assertEquals(ActionPadKeyMap.VK_SPACE, keys[5]);
    }

    private static ActionPadKeyMap.Page pageOf(String id) {
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) if (page.id.equals(id)) return page;
        throw new AssertionError(id);
    }

    private static int vkOf(ActionPadKeyMap.Page page, String label) {
        for (ActionPadKeyMap.Slot slot : page.slots) if (slot.label.equals(label)) return slot.vk;
        throw new AssertionError(label);
    }

    private static java.util.List<String> labels(ActionPadKeyMap.Page page) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (ActionPadKeyMap.Slot slot : page.slots) out.add(slot.label);
        return out;
    }

    @Test
    public void interfacePageHasHideUiSitAndFollowButNoSystemAchievementsOrBags() {
        java.util.List<String> labels = labels(pageOf("interface"));
        assertTrue(labels.contains("Hide UI") && labels.contains("Sit / stand") && labels.contains("Follow"));
        assertTrue(!labels.contains("System") && !labels.contains("Achievements") && !labels.contains("Bags"));
        assertEquals(12, labels.size());
        // A moved button must not stay on the Utility page too, or its id would be used twice.
        assertTrue(!labels(pageOf("utility")).contains("Hide UI") && !labels(pageOf("utility")).contains("Sit / stand"));
    }

    @Test
    public void chatPageHasCheerAndTwoEvenColumnsWithChannelsOnTheLeft() {
        java.util.List<String> labels = labels(pageOf("chat"));
        assertEquals(14, labels.size());
        assertTrue(labels.contains("Cheer"));
        for (String gone : new String[]{"Sit", "Follow", "Dismount"}) assertTrue(gone, !labels.contains(gone));
        assertEquals("Open chat", labels.get(0));
        assertEquals("Yell", labels.get(6));
    }

    @Test
    public void everyButtonIdIsUniqueAcrossAllPages() {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ActionPadKeyMap.Page page : ActionPadKeyMap.PAGES) {
            for (ActionPadKeyMap.Slot slot : page.slots) assertTrue(slot.id, seen.add(slot.id));
        }
    }

    @Test
    public void repliesStartWithHelloAndGoodbyeAndHaveGrats() {
        java.util.List<String> labels = labels(pageOf("replies"));
        assertEquals("Hello", labels.get(0));
        assertEquals("Goodbye", labels.get(1));
        assertTrue(labels.contains("Grats"));
    }

    @Test
    public void replyChannelsAreSayYellPartyRaidGuildAndUnknownMeansSay() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (ActionPadKeyMap.Channel c : ActionPadKeyMap.REPLY_CHANNELS) ids.add(c.id);
        assertEquals(java.util.Arrays.asList("say", "yell", "party", "raid", "guild"), ids);
        assertEquals("/raid ", ActionPadKeyMap.replyChannel("raid").prefix);
        assertEquals("/s ", ActionPadKeyMap.replyChannel("nonsense").prefix);
        for (ActionPadKeyMap.Channel c : ActionPadKeyMap.REPLY_CHANNELS) {
            for (ActionPadKeyMap.Slot slot : pageOf("replies").slots) {
                assertTrue(c.id + " " + slot.label, ActionPadKeyMap.canType(c.prefix + slot.macro));
            }
        }
    }

    @Test
    public void paddlesPageHasTheEightLAndEButtonsOnDistinctKeysAndFillsTheScreen() {
        ActionPadKeyMap.Page page = pageOf("paddles");
        assertEquals(java.util.Arrays.asList("E1", "E3", "L4", "L5", "R4", "R5", "E2", "E4"), labels(page));
        // Two rows, filled column by column: E1 L4 R4 E2 over E3 L5 R5 E4.
        assertEquals(2, page.rows);
        assertEquals(4, (page.slots.size() + page.rows - 1) / page.rows);
        assertTrue(page.fullWidth);
        assertEquals(0, page.slots.size() % 2);
        java.util.Set<Integer> keys = new java.util.HashSet<>();
        for (ActionPadKeyMap.Slot slot : page.slots) assertTrue(slot.label, keys.add(slot.vk));
        assertEquals(0x7C, vkOf(page, "L4"));   // L4 is F13
        assertEquals(0x83, vkOf(page, "E4"));   // E4 is F20
        assertEquals(0x7D, vkOf(page, "R4"));
        assertEquals(0x7E, vkOf(page, "L5"));
        assertEquals(0x7F, vkOf(page, "R5"));
        assertEquals(0x80, vkOf(page, "E1"));
        assertTrue(page.slots.size() <= ActionPadKeyMap.MAX_PAGE);
    }

    @Test
    public void thePickerCanChooseF13ToF24() {
        java.util.Set<String> names = new java.util.HashSet<>();
        for (ActionPadKeyMap.KeyDef key : ActionPadKeyMap.KEYS) names.add(key.label);
        for (int i = 13; i <= 24; i++) assertTrue("F" + i, names.contains("F" + i));
    }
}
