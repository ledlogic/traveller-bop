package com.github.ledlogic.travellerbop;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import com.googlecode.lanterna.terminal.Terminal;
import com.googlecode.lanterna.terminal.swing.SwingTerminalFontConfiguration;
import java.awt.Font;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;

/**
 * Entry point for Traveller: Balance of Power
 * Prompts for a Universal World Profile and launches the game.
 */
public class Main {

    private static final TextColor DARK_BLUE  = new TextColor.RGB(0, 0, 128);
    private static final TextColor MED_BLUE   = new TextColor.RGB(0, 0, 200);
    private static final TextColor YELLOW     = new TextColor.RGB(255, 215, 0);
    private static final TextColor WHITE      = TextColor.ANSI.WHITE;
    private static final TextColor CYAN       = new TextColor.RGB(0, 200, 200);
    private static final TextColor GRAY       = new TextColor.RGB(150, 150, 150);
    private static final TextColor GREEN      = new TextColor.RGB(50, 200, 50);
    private static final TextColor RED        = new TextColor.RGB(220, 50, 50);

    public static void main(String[] args) throws Exception {
        // Parse command line arguments:
        //   java -jar traveller-bop.jar [UWP] [--name "World Name"] [--uwp UWP] [--hex XXYY]
        // Examples:
        //   java -jar traveller-bop.jar B867974-B
        //   java -jar traveller-bop.jar --uwp B867974-B --name "Pashir" --hex 1809
        //   java -jar traveller-bop.jar B867974-B --name "Pashir" --hex 2307
        String uwpArg  = null;
        String nameArg = null;
        String hexArg  = null;
        for (int i = 0; i < args.length; i++) {
            if ("--uwp".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                uwpArg = args[++i].toUpperCase().trim();
            } else if ("--name".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                nameArg = args[++i].trim();
            } else if ("--hex".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                hexArg = args[++i].trim();
            } else if (uwpArg == null && args[i].matches("[A-EX][0-9A-F]{6}-[0-9A-G]")) {
                uwpArg = args[i].toUpperCase().trim();
            }
        }

        // Create Swing terminal for cross-platform compatibility
        // (Can also use DefaultTerminalFactory for system terminal)
        Terminal terminal;
        Screen screen;

        try {
            SwingTerminalFontConfiguration fontConfig =
                SwingTerminalFontConfiguration.newInstance(new Font("Courier New", Font.PLAIN, 18));

            DefaultTerminalFactory factory = new DefaultTerminalFactory();
            factory.setTerminalEmulatorTitle("Traveller: Balance of Power - Solomani Rim");
            factory.setInitialTerminalSize(new TerminalSize(120, 40));
            factory.setTerminalEmulatorFontConfiguration(fontConfig);
            terminal = factory.createTerminalEmulator();
        } catch (Exception e) {
            // Fall back to system terminal
            DefaultTerminalFactory factory = new DefaultTerminalFactory();
            factory.setPreferTerminalEmulator(false);
            terminal = factory.createTerminal();
        }

        screen = new TerminalScreen(terminal);
        screen.startScreen();
        screen.setCursorPosition(null);

        // Title screen before world selection
        runTitleScreen(screen);

        WorldEntry entry;
        if (uwpArg != null) {
            entry = new WorldEntry(nameArg != null ? nameArg : null, uwpArg, hexArg != null ? hexArg : "1809", "", "Custom");
        } else {
            entry = runSetupScreen(screen);
        }
        if (entry == null) {
            screen.stopScreen();
            return;
        }

        // Faction selection
        GameState.Faction faction = chooseFaction(screen);
        if (faction == null) {
            screen.stopScreen();
            return;
        }

        // Build world from UWP
        WorldProfile world = WorldProfile.createBorderWorld(entry.uwp, entry.name, entry.hex);

        // Generate nations from the world profile
        long seed = System.currentTimeMillis();
        WorldGenerator generator = new WorldGenerator(seed);
        List<Nation> nations = generator.generateNations(world);

        // Create game state
        GameState gameState = new GameState(world, nations, faction, seed);

        // Launch main game UI
        GameUI ui = new GameUI(screen, gameState);
        ui.run();
    }

    /**
     * Faction selection screen — choose Imperial or Solomani.
     */
    private static GameState.Faction chooseFaction(Screen screen) throws IOException, InterruptedException {
        screen.setCursorPosition(null);
        TextGraphics tg = screen.newTextGraphics();
        TerminalSize size = screen.getTerminalSize();
        int w = size.getColumns(), h = size.getRows();

        int selected = 0; // 0 = Imperial, 1 = Solomani

        while (true) {
            // Background
            tg.setBackgroundColor(DARK_BLUE);
            tg.setForegroundColor(DARK_BLUE);
            for (int row = 0; row < h; row++) tg.putString(0, row, " ".repeat(w));

            int cy = h / 2 - 8;

            drawS(tg, w/2-20, cy, "TRAVELLER: BALANCE OF POWER", YELLOW, DARK_BLUE);
            drawS(tg, w/2-18, cy+1, "CHOOSE YOUR ALLEGIANCE", CYAN, DARK_BLUE);
            drawS(tg, w/2-18, cy+2, "\u2550".repeat(36), GRAY, DARK_BLUE);

            // Each box is 26 chars wide (border + 24 inner + border)
            int impX = w/2 - 28, solX = w/2 + 2;

            // Imperial option
            boolean impSel = selected == 0;
            TextColor impBg = impSel ? MED_BLUE : DARK_BLUE;
            TextColor impFg = impSel ? YELLOW : new TextColor.RGB(200,170,0);
            TextColor impTx = impSel ? WHITE : GRAY;
            for (int row = cy+4; row <= cy+10; row++) { tg.setBackgroundColor(impBg); tg.setForegroundColor(impBg); tg.putString(impX, row, " ".repeat(26)); }
            drawS(tg, impX, cy+4,  "\u2554" + "\u2550".repeat(24) + "\u2557", impFg, impBg);
            drawS(tg, impX, cy+5,  "\u2551   THIRD IMPERIUM       \u2551", impFg, impBg);
            drawS(tg, impX, cy+6,  "\u2551   * Imperial Loyalist  \u2551", impTx, impBg);
            drawS(tg, impX, cy+7,  "\u2551                        \u2551", impFg, impBg);
            drawS(tg, impX, cy+8,  "\u2551   Defend the Imperium  \u2551", impTx, impBg);
            drawS(tg, impX, cy+9,  "\u2551   Reach 80% control    \u2551", impTx, impBg);
            drawS(tg, impX, cy+10, "\u255a" + "\u2550".repeat(24) + "\u255d", impFg, impBg);

            // Solomani option
            boolean solSel = selected == 1;
            TextColor solBg = solSel ? new TextColor.RGB(100,0,0) : DARK_BLUE;
            TextColor solFg = solSel ? new TextColor.RGB(255,100,100) : new TextColor.RGB(200,60,60);
            TextColor solTx = solSel ? WHITE : GRAY;
            for (int row = cy+4; row <= cy+10; row++) { tg.setBackgroundColor(solBg); tg.setForegroundColor(solBg); tg.putString(solX, row, " ".repeat(26)); }
            drawS(tg, solX, cy+4,  "\u2554" + "\u2550".repeat(24) + "\u2557", solFg, solBg);
            drawS(tg, solX, cy+5,  "\u2551   SOLOMANI CONFED.     \u2551", solFg, solBg);
            drawS(tg, solX, cy+6,  "\u2551   * Solomani Cause     \u2551", solTx, solBg);
            drawS(tg, solX, cy+7,  "\u2551                        \u2551", solFg, solBg);
            drawS(tg, solX, cy+8,  "\u2551   Liberate the worlds  \u2551", solTx, solBg);
            drawS(tg, solX, cy+9,  "\u2551   Reduce IMP to 20%    \u2551", solTx, solBg);
            drawS(tg, solX, cy+10, "\u255a" + "\u2550".repeat(24) + "\u255d", solFg, solBg);

            // Arrow indicator
            int arrowX = selected == 0 ? impX - 1 : solX - 1;
            drawS(tg, arrowX, cy+7, "\u25ba", WHITE, DARK_BLUE);

            drawS(tg, w/2-16, cy+12, "\u2190 \u2192  Select    [Enter] Confirm    [Esc] Quit", WHITE, DARK_BLUE);

            screen.refresh();

            KeyStroke key = waitForInput(screen, () -> {});
            TerminalSize newSz = screen.doResizeIfNecessary();
            if (newSz != null) { w = newSz.getColumns(); h = newSz.getRows(); }
            if (key == null) continue;
            KeyType kt = key.getKeyType();
            Character ch = key.getCharacter();

            if (kt == KeyType.Escape) return null;
            if (kt == KeyType.ArrowLeft  || kt == KeyType.ArrowUp)   selected = 0;
            if (kt == KeyType.ArrowRight || kt == KeyType.ArrowDown)  selected = 1;
            if (ch != null && (ch == '1' || ch == 'i' || ch == 'I')) selected = 0;
            if (ch != null && (ch == '2' || ch == 's' || ch == 'S')) selected = 1;
            if (kt == KeyType.Enter) {
                return selected == 0 ? GameState.Faction.IMPERIAL : GameState.Faction.SOLOMANI;
            }
        }
    }

    /** Represents a known world from the Solomani Front sourcebook. */
    static class WorldEntry {
        final String name, uwp, hex, tradeCodes, subsector;
        WorldEntry(String name, String uwp, String hex, String tradeCodes, String subsector) {
            this.name = name; this.uwp = uwp; this.hex = hex;
            this.tradeCodes = tradeCodes; this.subsector = subsector;
        }
        String label() {
            String tc = tradeCodes.isEmpty() ? "" : "  " + tradeCodes;
            return String.format("%-10s  %-16s  %-9s  %-4s  %s", subsector, name, uwp, hex, tc);
        }
    }

    /** Load world library from worlds.csv bundled in the jar resources. */
    private static WorldEntry[] loadWorldLibrary() {
        try (InputStream is = Main.class.getResourceAsStream("/worlds.csv");
             InputStreamReader isr = new InputStreamReader(is);
             CSVReader reader = new CSVReader(isr)) {
            if (is == null) throw new IllegalStateException("worlds.csv not found in resources");
            java.util.List<String[]> rows = reader.readAll();
            // Skip header row
            java.util.List<WorldEntry> worlds = new java.util.ArrayList<>();
            for (int i = 1; i < rows.size(); i++) {
                String[] r = rows.get(i);
                if (r.length >= 5) {
                    worlds.add(new WorldEntry(r[0].trim(), r[1].trim(), r[2].trim(), r[3].trim(), r[4].trim()));
                }
            }
            return worlds.toArray(new WorldEntry[0]);
        } catch (IOException | CsvException e) {
            throw new RuntimeException("Failed to load worlds.csv: " + e.getMessage(), e);
        }
    }

    private static final WorldEntry[] WORLD_LIBRARY = loadWorldLibrary();


    /** Display the TRAVELLER title screen and wait for a keypress. */
    private static void runTitleScreen(Screen screen) throws IOException, InterruptedException {
        TextGraphics tg = screen.newTextGraphics();
        Runnable draw = () -> {
            TerminalSize s = screen.getTerminalSize();
            int tw = s.getColumns(), th = s.getRows();
            tg.setForegroundColor(DARK_BLUE);
            tg.setBackgroundColor(DARK_BLUE);
            for (int row = 0; row < th; row++) tg.putString(0, row, " ".repeat(tw));

            int cy = th / 2 - 8;
            String[] title = {
                "  ████████╗██████╗  █████╗ ██╗   ██╗███████╗██╗     ██╗     ███████╗██████╗ ",
                "     ██╔══╝██╔══██╗██╔══██╗██║   ██║██╔════╝██║     ██║     ██╔════╝██╔══██╗",
                "     ██║   ██████╔╝███████║██║   ██║█████╗  ██║     ██║     █████╗  ██████╔╝",
                "     ██║   ██╔══██╗██╔══██║╚██╗ ██╔╝██╔══╝  ██║     ██║     ██╔══╝  ██╔══██╗",
                "     ██║   ██║  ██║██║  ██║ ╚████╔╝ ███████╗███████╗███████╗███████╗██║  ██║",
                "     ╚═╝   ╚═╝  ╚═╝╚═╝  ╚═╝  ╚═══╝  ╚══════╝╚══════╝╚══════╝╚══════╝╚═╝  ╚═╝",
            };
            // Draw title char-by-char: █ as red background space, box chars as red fg
            for (int i = 0; i < title.length; i++) {
                String line = title[i];
                for (int j = 0; j < line.length(); j++) {
                    char c = line.charAt(j);
                    if (c == '█') {
                        tg.setForegroundColor(RED);
                        tg.setBackgroundColor(RED);
                        tg.putString(2 + j, cy + i, " ");
                    } else if (c != ' ') {
                        tg.setForegroundColor(RED);
                        tg.setBackgroundColor(DARK_BLUE);
                        tg.putString(2 + j, cy + i, String.valueOf(c));
                    }
                }
            }
            tg.setForegroundColor(CYAN);  tg.setBackgroundColor(DARK_BLUE);
            tg.putString(15, cy + 7, "BALANCE OF POWER: SOLOMANI RIM");
            tg.setForegroundColor(WHITE); tg.setBackgroundColor(DARK_BLUE);
            tg.putString(20, cy + 8, "A Mongoose Traveller v2 Strategy Game");
            tg.setForegroundColor(GRAY);  tg.setBackgroundColor(DARK_BLUE);
            tg.putString(10, cy + 10, "╔" + "═".repeat(58) + "╗");
            tg.putString(10, cy + 11, "║  " + pad("The Third Imperium vs The Solomani Confederation", 56) + "║");
            tg.putString(10, cy + 12, "╚" + "═".repeat(58) + "╝");
            tg.setForegroundColor(WHITE); tg.setBackgroundColor(DARK_BLUE);
            tg.putString(18, cy + 14, "Press any key to begin...");
        };

        draw.run();
        screen.refresh();
        waitForInput(screen, draw);
    }

    /**
     * Setup screen — scrollable world library from The Solomani Front,
     * plus a custom UWP entry field.
     */
    private static WorldEntry runSetupScreen(Screen screen) throws IOException, InterruptedException {
        TextGraphics tg = screen.newTextGraphics();
        TerminalSize size = screen.getTerminalSize();
        int w = size.getColumns(), h = size.getRows();

        String uwpInput = "";
        String error    = "";
        int sel         = 0;          // selected library index
        int scroll      = 0;          // top visible index
        boolean typing  = false;      // custom UWP mode
        final int LIST_TOP  = 8;
        final int LIST_ROWS = h - 16; // visible rows for world list

        while (true) {
            // Clear
            tg.setForegroundColor(DARK_BLUE);
            tg.setBackgroundColor(DARK_BLUE);
            for (int row = 0; row < h; row++) tg.putString(0, row, " ".repeat(w));

            // Border
            tg.setForegroundColor(MED_BLUE);
            tg.putString(0, 0, "\u2554" + "\u2550".repeat(w-2) + "\u2557");
            for (int row = 1; row < h-1; row++) { tg.putString(0, row, "\u2551"); tg.putString(w-1, row, "\u2551"); }
            tg.putString(0, h-1, "\u255a" + "\u2550".repeat(w-2) + "\u255d");

            // Title
            drawS(tg, w/2-23, 2, "TRAVELLER: BALANCE OF POWER - SELECT BORDER WORLD", YELLOW, DARK_BLUE);
            drawS(tg, w/2-28, 3, "Dingir, Sol & Albadawi Subsectors  (Mongoose Traveller: Solomani Front)", CYAN, DARK_BLUE);

            // Column headers
            drawS(tg, 4, 5, "WORLD LIBRARY  (\u2191\u2193 scroll, Enter to select):", YELLOW, DARK_BLUE);
            drawS(tg, 4, 6, String.format("  %-10s  %-16s  %-9s  %-4s  %s", "SUBSECTOR", "NAME", "UWP", "HEX", "  TRADE CODES"), GRAY, DARK_BLUE);
            drawS(tg, 4, 7, "\u2500".repeat(w-8), GRAY, DARK_BLUE);

            // World list
            for (int i = 0; i < LIST_ROWS && (scroll + i) < WORLD_LIBRARY.length; i++) {
                int idx = scroll + i;
                boolean selected = !typing && idx == sel;
                String prefix = selected ? "\u25ba " : "  ";
                drawS(tg, 4, LIST_TOP + i, prefix + WORLD_LIBRARY[idx].label(),
                      selected ? WHITE : GRAY, selected ? MED_BLUE : DARK_BLUE);
            }

            // Scroll indicator
            if (WORLD_LIBRARY.length > LIST_ROWS) {
                drawS(tg, w-6, LIST_TOP, scroll > 0 ? "\u2191 more" : "      ", GRAY, DARK_BLUE);
                drawS(tg, w-6, LIST_TOP + LIST_ROWS - 1,
                      (scroll + LIST_ROWS < WORLD_LIBRARY.length) ? "\u2193 more" : "      ", GRAY, DARK_BLUE);
            }

            // Divider + custom entry
            int divRow = h - 7;
            drawS(tg, 4, divRow, "\u2500".repeat(w-8), GRAY, DARK_BLUE);
            drawS(tg, 4, divRow+1, "Or type a custom UWP below  [Tab] to switch mode:", typing ? WHITE : GRAY, DARK_BLUE);
            drawS(tg, 4, divRow+2, "\u250c" + "\u2500".repeat(11) + "\u2510", typing ? MED_BLUE : GRAY, DARK_BLUE);
            drawS(tg, 4, divRow+3, "\u2502 " + pad(uwpInput + (typing ? "_" : " "), 10) + "\u2502",
                  typing ? YELLOW : GRAY, DARK_BLUE);
            drawS(tg, 4, divRow+4, "\u2514" + "\u2500".repeat(11) + "\u2518", typing ? MED_BLUE : GRAY, DARK_BLUE);

            // Instructions
            drawS(tg, 4, h-2,
                  typing ? "[Enter] Confirm UWP  [Tab] Back to list  [Esc] Quit"
                         : "[Enter] Select world  [Tab] Custom UWP  [Esc] Quit",
                  GREEN, DARK_BLUE);

            if (!error.isEmpty()) drawS(tg, 20, divRow+3, " " + error + " ", RED, DARK_BLUE);

            screen.refresh();

            KeyStroke key = waitForInput(screen, () -> {});
            TerminalSize newSz = screen.doResizeIfNecessary();
            if (newSz != null) { w = newSz.getColumns(); h = newSz.getRows(); }
            if (key == null) continue;
            KeyType kt = key.getKeyType();
            Character ch = key.getCharacter();

            if (kt == KeyType.Escape) return null;

            if (kt == KeyType.Tab) {
                typing = !typing;
                error = "";
                if (typing) uwpInput = "";
            }

            if (!typing) {
                if (kt == KeyType.ArrowUp)   sel = Math.max(0, sel - 1);
                if (kt == KeyType.ArrowDown) sel = Math.min(WORLD_LIBRARY.length - 1, sel + 1);
                // Keep selection visible
                if (sel < scroll) scroll = sel;
                if (sel >= scroll + LIST_ROWS) scroll = sel - LIST_ROWS + 1;

                if (kt == KeyType.Enter) return WORLD_LIBRARY[sel];
            } else {
                if (kt == KeyType.Backspace && !uwpInput.isEmpty())
                    uwpInput = uwpInput.substring(0, uwpInput.length() - 1);
                else if (ch != null && uwpInput.length() < 9) {
                    char c = Character.toUpperCase(ch);
                    if (uwpInput.length() == 7) { if (c == '-') uwpInput += c; }
                    else if (Character.isLetterOrDigit(c)) uwpInput += c;
                }
                if (uwpInput.length() == 7 && !uwpInput.contains("-")) uwpInput += "-";

                if (kt == KeyType.Enter) {
                    String candidate = uwpInput.toUpperCase().trim();
                    if (isValidUWP(candidate)) {
                        return new WorldEntry(null, candidate, "1809", "", "Custom");
                    } else {
                        error = "Bad UWP - expected format: SAAHPGL-T";
                    }
                }
            }
        }
    }

    private static boolean isValidUWP(String uwp) {
        if (uwp == null) return false;
        String s = uwp.trim().toUpperCase();
        if (s.length() != 9) return false;
        if (s.charAt(7) != '-') return false;
        // First char must be A-E or X
        char starport = s.charAt(0);
        if (!"ABCDEX".contains(String.valueOf(starport))) return false;
        // Rest must be hex digits
        for (int i = 1; i < 7; i++) {
            char c = s.charAt(i);
            if (!Character.isDigit(c) && !(c >= 'A' && c <= 'F')) return false;
        }
        // Tech level
        char tech = s.charAt(8);
        return Character.isDigit(tech) || (tech >= 'A' && tech <= 'G');
    }

    private static void drawS(TextGraphics tg, int x, int y, String s, TextColor fg, TextColor bg) {
        tg.setForegroundColor(fg);
        tg.setBackgroundColor(bg);
        tg.putString(x, y, s);
    }

    private static String pad(String s, int len) {
        if (s.length() >= len) return s.substring(0, len);
        return s + " ".repeat(len - s.length());
    }

    /** Poll for input, calling redraw if the terminal resizes. */
    private static KeyStroke waitForInput(Screen screen, Runnable redraw)
            throws IOException, InterruptedException {
        while (true) {
            KeyStroke k = screen.pollInput();
            if (k != null) return k;
            TerminalSize newSize = screen.doResizeIfNecessary();
            if (newSize != null) {
                redraw.run();
                screen.refresh();
            }
            Thread.sleep(20);
        }
    }

}
