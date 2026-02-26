package com.github.ledlogic.travellerbop;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import java.io.IOException;
import java.util.List;
import java.util.Random;

/**
 * Main TUI renderer and game loop using Lanterna.
 * Inspired by classic DOS interfaces like Borland IDE and Norton Commander.
 * Uses box-drawing characters, colored panels, and keyboard-driven interaction.
 */
public class GameUI {
    private final Screen screen;
    private final TextGraphics tg;
    private GameState state;

    // Colors
    private static final TextColor DARK_BLUE   = new TextColor.RGB(0, 0, 128);
    private static final TextColor MED_BLUE    = new TextColor.RGB(0, 0, 200);
    private static final TextColor CYAN        = new TextColor.RGB(0, 200, 200);
    private static final TextColor YELLOW      = new TextColor.RGB(255, 215, 0);
    private static final TextColor WHITE       = TextColor.ANSI.WHITE;
    private static final TextColor RED         = new TextColor.RGB(220, 50, 50);
    private static final TextColor GREEN       = new TextColor.RGB(50, 200, 50);
    private static final TextColor GRAY        = new TextColor.RGB(150, 150, 150);
    private static final TextColor DARK_GRAY   = new TextColor.RGB(60, 60, 60);
    private static final TextColor IMPERIAL_COLOR = new TextColor.RGB(180, 140, 0);  // gold
    private static final TextColor SOLOMANI_COLOR = new TextColor.RGB(200, 50, 50);  // red
    private static final TextColor NEUTRAL_COLOR  = new TextColor.RGB(130, 130, 180);

    // Screen dimensions
    private int width, height;

    // UI State
    private int selectedNation = 0;
    private int viewMode = 0;  // 0=nations, 1=map, 2=log, 3=intel
    private String inputBuffer = "";
    private String inputPrompt = "";
    private boolean inputMode = false;
    private String inputAction = "";  // "credits" or "troops"
    private String statusLine = "";

    // Scrolling for log
    private int logScrollOffset = 0;

    public GameUI(Screen screen, GameState state) {
        this.screen = screen;
        this.tg = screen.newTextGraphics();
        this.state = state;
        TerminalSize size = screen.getTerminalSize();
        this.width = size.getColumns();
        this.height = size.getRows();
    }

    public void run() throws IOException, InterruptedException {
        screen.setCursorPosition(null);

        while (true) {
            refreshSize();
            drawMainScreen();
            screen.refresh();

            KeyStroke k = waitForInput(this::drawMainScreen);
            if (!handleInput(k)) break;

            if (state.phase == GameState.GamePhase.GAME_OVER) {
                refreshSize();
                drawGameOver();
                screen.refresh();
                waitForInput(this::drawGameOver);
                break;
            }
        }
        screen.stopScreen();
    }

    /** Poll for input, redrawing the correct screen if resized. */
    private KeyStroke waitForInput(Runnable redraw) throws IOException, InterruptedException {
        while (true) {
            KeyStroke k = screen.pollInput();
            if (k != null) return k;
            TerminalSize newSize = screen.doResizeIfNecessary();
            if (newSize != null) {
                width  = newSize.getColumns();
                height = newSize.getRows();
                redraw.run();
                screen.refresh();
            }
            Thread.sleep(20);
        }
    }

    /** Update width/height from current terminal size. */
    private void refreshSize() throws IOException {
        TerminalSize newSize = screen.doResizeIfNecessary();
        if (newSize != null) {
            width  = newSize.getColumns();
            height = newSize.getRows();
        } else {
            TerminalSize size = screen.getTerminalSize();
            width  = size.getColumns();
            height = size.getRows();
        }
    }

    private boolean handleInput(KeyStroke key) throws IOException {
        if (key == null) return true;

        // Input mode (number entry)
        if (inputMode) {
            return handleInputMode(key);
        }

        KeyType kt = key.getKeyType();
        Character ch = key.getCharacter();

        if (kt == KeyType.EOF || (ch != null && (ch == 'q' || ch == 'Q'))) {
            return false;
        }

        // Tab cycles view modes
        if (kt == KeyType.Tab) {
            viewMode = (viewMode + 1) % 4;
            return true;
        }

        // Function keys or letter shortcuts
        if (ch != null) {
            switch (Character.toLowerCase(ch)) {
                case '1': viewMode = 0; break;
                case '2': viewMode = 1; break;
                case '3': viewMode = 2; break;
                case '4': viewMode = 3; break;
                case 'c': startInput("credits"); break;
                case 't': startInput("troops"); break;
                case 'r': removeCredits(); break;
                case 'u': removeTroops(); break;
                case 'e':
                    if (state.phase == GameState.GamePhase.ALLOCATION) {
                        state.endTurn();
                        logScrollOffset = Math.max(0, state.messageLog.size() - 15);
                    }
                    break;
                default: break;
            }
        }

        if (kt == KeyType.ArrowUp) {
            if (viewMode == 2) logScrollOffset = Math.max(0, logScrollOffset - 1);
            else selectedNation = Math.max(0, selectedNation - 1);
        }
        if (kt == KeyType.ArrowDown) {
            if (viewMode == 2) logScrollOffset = Math.min(Math.max(0, state.messageLog.size() - 15), logScrollOffset + 1);
            else selectedNation = Math.min(state.nations.size() - 1, selectedNation + 1);
        }
        if (kt == KeyType.PageUp)   logScrollOffset = Math.max(0, logScrollOffset - 10);
        if (kt == KeyType.PageDown) logScrollOffset = Math.min(Math.max(0, state.messageLog.size() - 15), logScrollOffset + 10);

        return true;
    }

    private void startInput(String action) {
        inputMode = true;
        inputAction = action;
        inputBuffer = "";
        if (action.equals("credits")) {
            int avail = state.imperialCredits - state.getPendingCreditsTotal();
            inputPrompt = "Allocate credits to " + state.nations.get(selectedNation).name
                        + " (available: " + avail + "MCr): ";
        } else {
            int avail = state.imperialTroops - state.getPendingTroopsTotal();
            inputPrompt = "Deploy troops to " + state.nations.get(selectedNation).name
                        + " (available: " + avail + " battalions): ";
        }
    }

    private boolean handleInputMode(KeyStroke key) {
        KeyType kt = key.getKeyType();
        Character ch = key.getCharacter();

        if (kt == KeyType.Escape) {
            inputMode = false;
            return true;
        }
        if (kt == KeyType.Enter) {
            inputMode = false;
            try {
                int amount = Integer.parseInt(inputBuffer);
                if (inputAction.equals("credits")) {
                    if (!state.allocateCredits(selectedNation, amount))
                        statusLine = "Insufficient credits!";
                    else statusLine = "Allocated " + amount + "MCr to " + state.nations.get(selectedNation).name;
                } else {
                    if (!state.allocateTroops(selectedNation, amount))
                        statusLine = "Insufficient troops!";
                    else statusLine = "Deployed " + amount + " battalions to " + state.nations.get(selectedNation).name;
                }
            } catch (NumberFormatException e) {
                statusLine = "Invalid number.";
            }
            return true;
        }
        if (kt == KeyType.Backspace && inputBuffer.length() > 0)
            inputBuffer = inputBuffer.substring(0, inputBuffer.length() - 1);
        else if (ch != null && Character.isDigit(ch) && inputBuffer.length() < 6)
            inputBuffer += ch;

        return true;
    }

    private void removeCredits() {
        int cur = state.pendingPlayerCredits[selectedNation];
        if (cur > 0) {
            int remove = Math.min(cur, 10);
            state.deallocateCredits(selectedNation, remove);
            statusLine = "Recalled " + remove + "MCr from " + state.nations.get(selectedNation).name;
        }
    }

    private void removeTroops() {
        int cur = state.pendingPlayerTroops[selectedNation];
        if (cur > 0) {
            int remove = Math.min(cur, 3);
            state.deallocateTroops(selectedNation, remove);
            statusLine = "Recalled " + remove + " battalions from " + state.nations.get(selectedNation).name;
        }
    }

    // ========== DRAWING ===========

    private void drawMainScreen() {
        screen.clear();
        // Background
        fill(0, 0, width, height, ' ', DARK_BLUE, DARK_BLUE);

        // Title bar
        fill(0, 0, width, 1, ' ', DARK_BLUE, MED_BLUE);
        drawText(1, 0,
            "TRAVELLER: BALANCE OF POWER  |  " + state.world.name + " (" + state.world.uwp + ")" +
            "  |  Turn " + state.turn + "/" + state.maxTurns +
            "  |  Hex: " + state.world.sectorHex,
            YELLOW, MED_BLUE);

        // Menu bar row 1
        fill(0, 1, width, 1, ' ', DARK_GRAY, DARK_GRAY);
        String[] tabs = {"[1]Nations", "[2]Map", "[3]Log", "[4]Intel"};
        int tx = 1;
        for (int i = 0; i < tabs.length; i++) {
            boolean active = viewMode == i;
            fill(tx, 1, tabs[i].length() + 2, 1, ' ',
                active ? WHITE : GRAY, active ? MED_BLUE : DARK_GRAY);
            drawText(tx + 1, 1, tabs[i], active ? YELLOW : GRAY, active ? MED_BLUE : DARK_GRAY);
            tx += tabs[i].length() + 3;
        }

        // Resource bar
        drawResourceBar(2);

        // Main content area (rows 3 to height-5)
        int contentTop = 3;
        int contentBottom = height - 5;

        switch (viewMode) {
            case 0: drawNationsView(contentTop, contentBottom); break;
            case 1: drawHexMap(contentTop, contentBottom); break;
            case 2: drawLog(contentTop, contentBottom); break;
            case 3: drawIntel(contentTop, contentBottom); break;
        }

        // Control panel (bottom)
        drawControlPanel(height - 4);

        // Status line
        fill(0, height - 1, width, 1, ' ', DARK_BLUE, MED_BLUE);
        String status = inputMode ? (inputPrompt + inputBuffer + "_")
                       : (statusLine.isEmpty() ? "Ready. Use arrow keys to select nation. [C]redits [T]roops [R]emove credits [U]nload troops [E]nd turn [Q]uit" : statusLine);
        drawText(1, height - 1, status.length() > width - 2 ? status.substring(0, width - 2) : status, WHITE, MED_BLUE);
    }

    private void drawResourceBar(int row) {
        fill(0, row, width, 1, ' ', DARK_GRAY, DARK_GRAY);

        double impPct   = state.getImperialControlPercent();
        double playerPct = state.getPlayerControlPercent();
        boolean playerIsImp = state.playerFaction == GameState.Faction.IMPERIAL;

        int playerCr = state.getPlayerCredits();
        int playerTr = state.getPlayerTroops();
        int aiCr     = playerIsImp ? state.solomaniCredits : state.imperialCredits;
        TextColor playerColor = playerIsImp ? IMPERIAL_COLOR : SOLOMANI_COLOR;
        TextColor aiColor     = playerIsImp ? SOLOMANI_COLOR : IMPERIAL_COLOR;
        String playerTag = state.getPlayerName().toUpperCase().substring(0,3);
        String aiTag     = state.getAIName().toUpperCase().substring(0,3);

        // Player resources
        drawText(1, row, "| " + playerTag + ": ", playerColor, DARK_GRAY);
        drawText(8, row, playerCr + "MCr", YELLOW, DARK_GRAY);
        drawText(15, row, "/" + (playerCr - state.getPendingCreditsTotal()) + " avail", GRAY, DARK_GRAY);
        drawText(31, row, "Troops:" + playerTr + "/" + (playerTr - state.getPendingTroopsTotal()) + " avail", CYAN, DARK_GRAY);

        // Control bar — always shows IMP on right, SOL on left
        int barStart = 55, barWidth = 30;
        int impBar = (int)(impPct * barWidth / 100.0);
        drawText(barStart - 4, row, "SOL", SOLOMANI_COLOR, DARK_GRAY);
        fill(barStart, row, barWidth, 1, '\u2588', SOLOMANI_COLOR, DARK_GRAY);
        fill(barStart, row, impBar, 1, '\u2588', IMPERIAL_COLOR, DARK_GRAY);
        drawText(barStart + barWidth + 1, row, "IMP", IMPERIAL_COLOR, DARK_GRAY);
        drawText(barStart + barWidth + 5, row, String.format("%.0f%%", playerPct) + " (" + playerTag + ")", playerColor, DARK_GRAY);

        drawText(barStart + barWidth + 17, row, "| " + aiTag + ": " + aiCr + "MCr", aiColor, DARK_GRAY);
    }

    private void drawNationsView(int top, int bottom) {
        // Left panel: nation list
        // Layout: alChar@1, name@3 (max 16), "[bar]"@21..32, alloc@34 (8 chars avail)
        int listWidth = 44;
        drawBox(0, top, listWidth, bottom - top, "NATIONS", MED_BLUE, WHITE);

        for (int i = 0; i < state.nations.size(); i++) {
            Nation n = state.nations.get(i);
            int y = top + 1 + i;
            if (y >= bottom - 1) break;
            boolean selected = (i == selectedNation);

            TextColor bg = selected ? MED_BLUE : DARK_BLUE;
            TextColor fg = selected ? YELLOW : WHITE;
            fill(1, y, listWidth - 2, 1, ' ', fg, bg);

            // Allegiance indicator
            TextColor alColor = loyaltyColor(n.getLoyalty());
            String alChar = String.valueOf(n.getAllegianceChar());
            drawText(1, y, alChar, alColor, bg);

            // Nation name (truncated to 16 chars)
            String name = n.name.length() > 16 ? n.name.substring(0, 16) : n.name;
            drawText(3, y, name, fg, bg);

            // Loyalty bar at col 21
            int barX = 21;
            int loy = n.getLoyalty();
            int barLen = Math.abs(loy) / 10;
            TextColor barCol = loyaltyColor(loy);
            drawText(barX, y, "[", GRAY, bg);
            for (int b = 0; b < 10; b++) {
                boolean filled = (loy > 0) ? b < barLen : b >= (10 - barLen);
                fill(barX + 1 + b, y, 1, 1, filled ? '\u2588' : ' ', barCol, bg);
            }
            drawText(barX + 11, y, "]", GRAY, bg);

            // Pending allocations at col 34 — 8 chars available before border
            int pc = state.pendingPlayerCredits[i];
            int pt = state.pendingPlayerTroops[i];
            if (pc > 0 || pt > 0) {
                String alloc = (pc > 0 ? pc + "M" : "") + (pt > 0 ? (pc > 0 ? " " : "") + pt + "T" : "");
                drawText(barX + 13, y, alloc, GREEN, bg);
            }
        }

        // Right panel: selected nation detail
        int detailX = listWidth;
        int detailW = width - listWidth;
        drawBox(detailX, top, detailW, bottom - top, "NATION DETAIL", MED_BLUE, WHITE);

        if (selectedNation >= 0 && selectedNation < state.nations.size()) {
            drawNationDetail(state.nations.get(selectedNation), selectedNation,
                            detailX + 1, top + 1, detailW - 2, bottom - top - 2);
        }
    }

    private void drawNationDetail(Nation n, int idx, int x, int y, int w, int h) {
        int row = y;

        // Header
        drawText(x, row++, truncate(n.name, w), YELLOW, DARK_BLUE);
        drawText(x, row++, n.leaderTitle + " " + n.leaderName, CYAN, DARK_BLUE);
        drawText(x, row++, "Ideology: " + n.ideology, WHITE, DARK_BLUE);
        row++;

        // Allegiance
        String alLabel = n.getAllegianceLabel();
        TextColor alColor = loyaltyColor(n.getLoyalty());
        drawText(x, row, "Allegiance: ", GRAY, DARK_BLUE);
        drawText(x + 12, row++, String.format("%-12s (%+d)", alLabel, n.getLoyalty()), alColor, DARK_BLUE);

        // Stats bars
        drawStatBar(x, row++, "Stability", n.getStability(), w, new TextColor.RGB(100,200,100));
        drawStatBar(x, row++, "Military ", n.getMilitary(), w, new TextColor.RGB(200,100,100));
        drawStatBar(x, row++, "Economy  ", n.getEconomy(), w, new TextColor.RGB(200,200,50));

        row++;
        drawText(x, row++, "Population: " + n.getPopulation() + "M citizens", WHITE, DARK_BLUE);
        drawText(x, row++, "Imp.Score: " + n.getImperialScore() + "M / Sol.Score: " + n.getSolomaniScore() + "M", GRAY, DARK_BLUE);

        row++;
        // Current turn allocations
        drawText(x, row++, "YOUR ORDERS THIS TURN:", YELLOW, DARK_BLUE);
        int pc = state.pendingPlayerCredits[idx];
        int pt = state.pendingPlayerTroops[idx];
        drawText(x, row++, "  Credits : " + pc + " MCr", pc > 0 ? GREEN : GRAY, DARK_BLUE);
        drawText(x, row++, "  Troops  : " + pt + " battalions", pt > 0 ? GREEN : GRAY, DARK_BLUE);

        row++;
        drawText(x, row++, "LAST TURN EVENTS:", YELLOW, DARK_BLUE);
        for (String ev : n.getEvents()) {
            if (row >= y + h) break;
            drawText(x, row++, "  " + truncate(ev, w - 2), GRAY, DARK_BLUE);
        }
        if (n.getEvents().isEmpty()) drawText(x, row, "  (none)", DARK_GRAY, DARK_BLUE);
    }

    private void drawStatBar(int x, int y, String label, int value, int width, TextColor color) {
        drawText(x, y, label + " ", GRAY, DARK_BLUE);
        int barStart = x + 10;
        int barLen = Math.max(0, Math.min(20, value / 5));
        drawText(barStart, y, "[", GRAY, DARK_BLUE);
        for (int i = 0; i < 20; i++) {
            fill(barStart + 1 + i, y, 1, 1, i < barLen ? '\u2588' : '\u2591', i < barLen ? color : DARK_GRAY, DARK_BLUE);
        }
        drawText(barStart + 21, y, "]", GRAY, DARK_BLUE);
        drawText(barStart + 23, y, String.format("%3d", value), WHITE, DARK_BLUE);
    }

    /**
     * Draws a stylized hex map representation of the world.
     * Shows the classic Traveller sector-style hex grid with world data.
     * Inspired by travellermap.com hex layouts.
     */
    private void drawHexMap(int top, int bottom) {
        drawBox(0, top, width, bottom - top, "WORLD MAP: " + state.world.name + " SYSTEM", MED_BLUE, WHITE);

        int mx = 1, my = top + 1;

        // UWP data display
        drawText(mx, my, "Universal World Profile:", YELLOW, DARK_BLUE);
        drawText(mx + 25, my, state.world.uwp, CYAN, DARK_BLUE);
        drawText(mx, my + 1, "Starport : " + state.world.starportName, WHITE, DARK_BLUE);
        drawText(mx, my + 2, "Atmo     : " + state.world.atmosphereDesc, WHITE, DARK_BLUE);
        drawText(mx, my + 3, "Pop      : " + state.world.populationDesc, WHITE, DARK_BLUE);
        drawText(mx, my + 4, "Gov      : " + state.world.governmentType, WHITE, DARK_BLUE);
        drawText(mx, my + 5, "Tech     : " + state.world.techLevel + " (" + techDesc(state.world.techLevel) + ")", WHITE, DARK_BLUE);
        drawText(mx, my + 6, "Trade    : " + state.world.tradeClassifications, GREEN, DARK_BLUE);

        // Draw a stylized hex grid (6-wide sector view)
        // Show this world and surrounding hexes
        int hexStartX = 55;
        int hexStartY = my;
        drawText(hexStartX, hexStartY - 1, "SUBSECTOR MAP", YELLOW, DARK_BLUE);

        // Render 5x4 hex grid
        for (int col = 0; col < 5; col++) {
            for (int row2 = 0; row2 < 4; row2++) {
                int px = hexStartX + col * 12;
                int py = hexStartY + row2 * 4 + (col % 2 == 1 ? 2 : 0);
                if (py + 3 >= bottom) continue;

                boolean isCurrentWorld = (col == 2 && row2 == 1);
                boolean hasWorld = isCurrentWorld || (new Random((long)(col * 31 + row2 * 7)).nextInt(3) > 0);

                drawHex(px, py, isCurrentWorld, hasWorld, col, row2);
            }
        }

        // Allegiance map
        int alY = my + 8;
        drawText(mx, alY, "REGIONAL ALLEGIANCE MAP:", YELLOW, DARK_BLUE);
        alY++;
        for (Nation n : state.nations) {
            if (alY >= bottom - 1) break;
            TextColor col = loyaltyColor(n.getLoyalty());
            String bar = "\u2588\u2588";
            drawText(mx, alY, bar, col, DARK_BLUE);
            drawText(mx + 3, alY, truncate(n.name, 28), WHITE, DARK_BLUE);
            drawText(mx + 32, alY, String.format("%s (%+d)", n.getAllegianceLabel(), n.getLoyalty()), col, DARK_BLUE);
            alY++;
        }
    }

    private void drawHex(int px, int py, boolean current, boolean hasWorld, int col, int row) {
        TextColor hexColor = current ? YELLOW : (hasWorld ? CYAN : DARK_GRAY);
        TextColor bgColor = DARK_BLUE;

        // Simple hex outline using box chars
        //    /----\
        //   /      \
        //  |  DATA  |
        //   \      /
        //    \----/
        String hexNum = String.format("%02d%02d", col + 1, row + 1);

        if (current) {
            drawText(px, py,     "   \u250c\u2500\u2500\u2500\u2500\u2500\u2510", hexColor, bgColor);
            drawText(px, py + 1, "  \u2502  \u2605  \u2502", hexColor, bgColor);
            drawText(px, py + 2, "  \u2502" + state.world.uwp.substring(0, 4) + " \u2502", YELLOW, bgColor);
            drawText(px, py + 3, "   \u2514\u2500\u2500\u2500\u2500\u2500\u2518", hexColor, bgColor);
            drawText(px + 1, py + 4, hexNum, GREEN, bgColor);
        } else if (hasWorld) {
            char worldChar = (col + row) % 3 == 0 ? '\u25cf' : (col % 2 == 0 ? '\u25c6' : '\u2022');
            drawText(px, py,     "   \u250c\u2500\u2500\u2500\u2500\u2500\u2510", hexColor, bgColor);
            drawText(px, py + 1, "  \u2502   " + worldChar + "  \u2502", hexColor, bgColor);
            drawText(px, py + 2, "  \u2502       \u2502", hexColor, bgColor);
            drawText(px, py + 3, "   \u2514\u2500\u2500\u2500\u2500\u2500\u2518", hexColor, bgColor);
            drawText(px + 1, py + 4, hexNum, GRAY, bgColor);
        } else {
            drawText(px, py,     "   \u250c\u2500\u2500\u2500\u2500\u2500\u2510", DARK_GRAY, bgColor);
            drawText(px, py + 1, "  \u2502       \u2502", DARK_GRAY, bgColor);
            drawText(px, py + 2, "  \u2502       \u2502", DARK_GRAY, bgColor);
            drawText(px, py + 3, "   \u2514\u2500\u2500\u2500\u2500\u2500\u2518", DARK_GRAY, bgColor);
            drawText(px + 1, py + 4, hexNum, DARK_GRAY, bgColor);
        }
    }

    private void drawLog(int top, int bottom) {
        drawBox(0, top, width, bottom - top, "IMPERIAL COMMUNIQUE LOG", MED_BLUE, WHITE);

        List<String> log = state.messageLog;
        int visLines = bottom - top - 2;
        int start = Math.max(0, Math.min(logScrollOffset, log.size() - visLines));
        start = Math.max(0, start);

        for (int i = 0; i < visLines && (start + i) < log.size(); i++) {
            String line = log.get(start + i);
            TextColor color = WHITE;
            if (line.startsWith("===")) color = YELLOW;
            else if (line.startsWith("[IMP]")) color = IMPERIAL_COLOR;
            else if (line.startsWith("[SOL]")) color = SOLOMANI_COLOR;
            else if (line.startsWith("---")) color = CYAN;
            else if (line.contains("VICTORY")) color = GREEN;
            else if (line.contains("destabiliz")) color = RED;
            drawText(1, top + 1 + i, truncate(line, width - 2), color, DARK_BLUE);
        }

        // Scroll indicator
        drawText(width - 20, top, String.format("[%d-%d/%d] PgUp/PgDn",
            start + 1, Math.min(start + visLines, log.size()), log.size()), GRAY, MED_BLUE);
    }

    private void drawIntel(int top, int bottom) {
        drawBox(0, top, width, bottom - top, "INTELLIGENCE BRIEFING", MED_BLUE, WHITE);
        int x = 1, y = top + 1;

        // World briefing
        drawText(x, y++, "WORLD: " + state.world.name + "  HEX: " + state.world.sectorHex, YELLOW, DARK_BLUE);
        drawText(x, y++, state.world.uwp + "  " + state.world.tradeClassifications, CYAN, DARK_BLUE);
        y++;
        drawText(x, y++, "STRATEGIC SITUATION:", YELLOW, DARK_BLUE);
        drawText(x, y++, "  Imperial Control: " + String.format("%.1f%%", state.getImperialControlPercent()), IMPERIAL_COLOR, DARK_BLUE);
        drawText(x, y++, "  Solomani Control: " + String.format("%.1f%%", 100 - state.getImperialControlPercent()), SOLOMANI_COLOR, DARK_BLUE);
        drawText(x, y++, "  Global Tension  : " + state.globalTension + "/100", RED, DARK_BLUE);
        y++;

        drawText(x, y++, "NATION INTELLIGENCE SUMMARY:", YELLOW, DARK_BLUE);

        // Table header
        String header = String.format("  %-22s %-12s %5s %5s %5s %5s",
            "Nation", "Leader", "Loy", "Stab", "Mil", "Eco");
        drawText(x, y++, header, CYAN, DARK_BLUE);
        drawText(x, y++, "  " + "\u2500".repeat(Math.min(65, width - 4)), GRAY, DARK_BLUE);

        for (Nation n : state.nations) {
            if (y >= bottom - 1) break;
            TextColor col = loyaltyColor(n.getLoyalty());
            String row = String.format("  %-22s %-12s %+5d %5d %5d %5d",
                truncate(n.name, 22),
                truncate(n.leaderName, 12),
                n.getLoyalty(), n.getStability(), n.getMilitary(), n.getEconomy());
            drawText(x, y++, row, col, DARK_BLUE);
        }

        y++;
        drawText(x, y++, "TURN RESOURCES:", YELLOW, DARK_BLUE);
        boolean playerIsImp = state.playerFaction == GameState.Faction.IMPERIAL;
        drawText(x, y++, "  " + state.getPlayerName() + " (YOU): " + state.getPlayerCredits() + "MCr, " + state.getPlayerTroops() + " bns",
            playerIsImp ? IMPERIAL_COLOR : SOLOMANI_COLOR, DARK_BLUE);
        int aiCr = playerIsImp ? state.solomaniCredits : state.imperialCredits;
        int aiTr = playerIsImp ? state.solomaniTroops  : state.imperialTroops;
        drawText(x, y++, "  " + state.getAIName() + " (AI):  " + aiCr + "MCr, " + aiTr + " bns (estimate)",
            playerIsImp ? SOLOMANI_COLOR : IMPERIAL_COLOR, DARK_BLUE);
    }

    private void drawControlPanel(int top) {
        fill(0, top, width, 4, ' ', DARK_GRAY, DARK_GRAY);
        drawText(1, top, "\u2554" + "\u2550".repeat(width - 2) + "\u2557", GRAY, DARK_GRAY);

        // Left: selected nation quick info
        if (selectedNation >= 0 && selectedNation < state.nations.size()) {
            Nation n = state.nations.get(selectedNation);
            TextColor col = loyaltyColor(n.getLoyalty());
            drawText(2, top + 1, "SELECTED: " + truncate(n.name, 20), YELLOW, DARK_GRAY);
            drawText(2, top + 2, n.leaderTitle + " " + n.leaderName, CYAN, DARK_GRAY);
            drawText(2, top + 3, n.getAllegianceLabel(), col, DARK_GRAY);
        }

        // Center: controls
        int cx = 30;
        drawText(cx, top + 1, "[C] Add Credits  [R] Remove Credits", WHITE, DARK_GRAY);
        drawText(cx, top + 2, "[T] Add Troops   [U] Remove Troops", WHITE, DARK_GRAY);
        drawText(cx, top + 3, "[E] End Turn                        ", GREEN, DARK_GRAY);

        // Right: victory progress from player perspective
        int rx = width - 32;
        boolean playerIsImp = state.playerFaction == GameState.Faction.IMPERIAL;
        TextColor playerColor = playerIsImp ? IMPERIAL_COLOR : SOLOMANI_COLOR;
        double pct = state.getPlayerControlPercent();
        drawText(rx, top + 1, state.getPlayerName().toUpperCase() + " CONTROL (YOU):", playerColor, DARK_GRAY);
        drawText(rx, top + 2, String.format("%.1f%%  (need 80%% to win)", pct), YELLOW, DARK_GRAY);
        drawText(rx, top + 3, "Turn " + state.turn + " of " + state.maxTurns, GRAY, DARK_GRAY);

        drawText(1, top + 3, "\u255a" + "\u2550".repeat(width - 2) + "\u255d", GRAY, DARK_GRAY);
    }

    private void drawGameOver() {
        screen.clear();
        fill(0, 0, width, height, ' ', DARK_BLUE, DARK_BLUE);

        double impPct = state.getImperialControlPercent();  // 0..100
        boolean imperialWin = impPct >= 80.0 || (impPct > 50.0 && state.turn > state.maxTurns);
        boolean solomaniWin = impPct <= 20.0 || (impPct <= 50.0 && state.turn > state.maxTurns);
        boolean playerWon   = (state.playerFaction == GameState.Faction.IMPERIAL && imperialWin)
                           || (state.playerFaction == GameState.Faction.SOLOMANI && solomaniWin);
        TextColor winColor  = imperialWin ? IMPERIAL_COLOR : SOLOMANI_COLOR;
        TextColor resultColor = playerWon ? GREEN : RED;

        int cy = height / 2 - 6;
        drawText(width/2 - 22, cy,   "\u2554" + "\u2550".repeat(44) + "\u2557", winColor, DARK_BLUE);
        drawText(width/2 - 22, cy+1, "\u2551" + " ".repeat(44) + "\u2551", winColor, DARK_BLUE);
        drawText(width/2 - 22, cy+2, "\u2551" + pad("G A M E   O V E R", 44) + "\u2551", YELLOW, DARK_BLUE);
        drawText(width/2 - 22, cy+3, "\u2551" + " ".repeat(44) + "\u2551", winColor, DARK_BLUE);

        String factionResult = imperialWin ? "IMPERIAL VICTORY!" : "SOLOMANI CONFEDERATION WINS!";
        drawText(width/2 - 22, cy+4, "\u2551" + pad(factionResult, 44) + "\u2551", winColor, DARK_BLUE);
        drawText(width/2 - 22, cy+5, "\u2551" + " ".repeat(44) + "\u2551", winColor, DARK_BLUE);

        String playerResult = playerWon ? ">>> YOU WIN, COMMANDER! <<<" : ">>> DEFEAT. The enemy has prevailed. <<<";
        drawText(width/2 - 22, cy+6, "\u2551" + pad(playerResult, 44) + "\u2551", resultColor, DARK_BLUE);
        drawText(width/2 - 22, cy+7, "\u2551" + " ".repeat(44) + "\u2551", winColor, DARK_BLUE);
        drawText(width/2 - 22, cy+8, "\u2551" + pad("Playing as: " + state.getPlayerName(), 44) + "\u2551", WHITE, DARK_BLUE);
        drawText(width/2 - 22, cy+9, "\u2551" + pad("Imperial control: " + String.format("%.1f%%", impPct) + " after " + (state.turn-1) + " turns", 44) + "\u2551", GRAY, DARK_BLUE);
        drawText(width/2 - 22, cy+10, "\u2551" + " ".repeat(44) + "\u2551", winColor, DARK_BLUE);
        drawText(width/2 - 22, cy+11, "\u255a" + "\u2550".repeat(44) + "\u255d", winColor, DARK_BLUE);

        drawText(width/2 - 12, cy+13, "Press any key to exit...", WHITE, DARK_BLUE);
    }

    // ========== HELPERS ===========

    private TextColor loyaltyColor(int loyalty) {
        if (loyalty >= 60)  return IMPERIAL_COLOR;
        if (loyalty >= 20)  return new TextColor.RGB(200, 180, 50);
        if (loyalty >= -20) return NEUTRAL_COLOR;
        if (loyalty >= -60) return new TextColor.RGB(200, 100, 80);
        return SOLOMANI_COLOR;
    }

    private void drawBox(int x, int y, int w, int h, String title, TextColor border, TextColor titleColor) {
        // Top border
        drawText(x, y, "\u2554" + "\u2550".repeat(w - 2) + "\u2557", border, DARK_BLUE);
        // Title
        if (title != null && !title.isEmpty()) {
            String t = " " + title + " ";
            drawText(x + 2, y, t, titleColor, DARK_BLUE);
        }
        // Sides
        for (int row = y + 1; row < y + h - 1; row++) {
            fill(x, row, 1, 1, '\u2551', border, DARK_BLUE);
            fill(x + w - 1, row, 1, 1, '\u2551', border, DARK_BLUE);
            fill(x + 1, row, w - 2, 1, ' ', WHITE, DARK_BLUE);
        }
        // Bottom
        drawText(x, y + h - 1, "\u255a" + "\u2550".repeat(w - 2) + "\u255d", border, DARK_BLUE);
    }

    private void fill(int x, int y, int w, int h, char c, TextColor fg, TextColor bg) {
        if (y >= height || x >= width) return;
        tg.setForegroundColor(fg);
        tg.setBackgroundColor(bg);
        for (int row = y; row < y + h && row < height; row++) {
            for (int col = x; col < x + w && col < width; col++) {
                if (col >= 0 && row >= 0) tg.putString(col, row, String.valueOf(c));
            }
        }
    }

    private void drawText(int x, int y, String text, TextColor fg, TextColor bg) {
        if (y < 0 || y >= height || x >= width) return;
        tg.setForegroundColor(fg);
        tg.setBackgroundColor(bg);
        int avail = width - x;
        if (avail <= 0) return;
        String t = text.length() > avail ? text.substring(0, avail) : text;
        tg.putString(x, y, t);
    }

    private String pad(String s, int len) {
        if (s.length() >= len) return s.substring(0, len);
        int left = (len - s.length()) / 2;
        int right = len - s.length() - left;
        return " ".repeat(left) + s + " ".repeat(right);
    }

    private String truncate(String s, int len) {
        if (s == null) return "";
        return s.length() > len ? s.substring(0, len - 1) + "\u2026" : s;
    }

    private String techDesc(int tech) {
        if (tech <= 1)  return "Primitive";
        if (tech <= 3)  return "Industrial";
        if (tech <= 5)  return "Mechanical";
        if (tech <= 7)  return "Nuclear";
        if (tech <= 9)  return "Early Space";
        if (tech <= 11) return "Early Stellar";
        if (tech <= 13) return "Average Stellar";
        if (tech <= 15) return "Imperial Standard";
        return "Ultra-Tech";
    }
}
