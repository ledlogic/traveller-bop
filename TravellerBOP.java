import java.io.*;
import java.util.*;

/**
 * ============================================================
 *   TRAVELLER: BALANCE OF POWER - SOLOMANI RIM
 *   Third Imperium vs Solomani Confederation
 *   Mongoose Traveller v2 Compatible
 * ============================================================
 * 
 * Standalone version - requires NO external dependencies.
 * Uses ANSI escape codes for the classic DOS-style TUI.
 * 
 * Run with:  java -cp . StandaloneGame [UWP]
 * Example:   java -cp . StandaloneGame B867974-B
 * 
 * The game uses the Mongoose Traveller v2 Universal World Profile
 * to generate a contested border world between the Third Imperium
 * and the Solomani Confederation.
 */
public class TravellerBOP {

    // ========== ANSI TERMINAL ==========
    static final String ESC = "\033[";
    static final String RESET = "\033[0m";
    static final String CLEAR = "\033[2J\033[H";
    static final String HIDE_CURSOR = "\033[?25l";
    static final String SHOW_CURSOR = "\033[?25h";

    static String fg(int r, int g, int b) { return ESC + "38;2;" + r + ";" + g + ";" + b + "m"; }
    static String bg(int r, int g, int b) { return ESC + "48;2;" + r + ";" + g + ";" + b + "m"; }

    // Color palette
    static final String C_YELLOW   = fg(255,215,0);
    static final String C_WHITE    = fg(255,255,255);
    static final String C_CYAN     = fg(0,210,210);
    static final String C_GRAY     = fg(150,150,150);
    static final String C_DGRAY    = fg(80,80,80);
    static final String C_RED      = fg(220,50,50);
    static final String C_GREEN    = fg(50,210,50);
    static final String C_GOLD     = fg(220,170,0);       // Imperial gold
    static final String C_SOLRED   = fg(220,60,60);       // Solomani red
    static final String C_NEUTRAL  = fg(130,130,200);

    static final String B_DBLUE    = bg(0,0,80);
    static final String B_MBLUE    = bg(0,0,150);
    static final String B_DGRAY    = bg(35,35,35);
    static final String B_BLACK    = bg(10,10,15);

    static PrintStream OUT = System.out;
    static BufferedReader IN = new BufferedReader(new InputStreamReader(System.in));

    static void mv(int x, int y) { OUT.print(ESC + (y+1) + ";" + (x+1) + "H"); }
    static void put(int x, int y, String t, String fg, String bg) {
        mv(x, y); OUT.print(bg + fg + t + RESET);
    }
    static void fill(int x, int y, int w, char c, String fg, String bg) {
        mv(x, y);
        OUT.print(bg + fg + String.valueOf(c).repeat(Math.max(0,w)) + RESET);
    }
    static void flush() { OUT.flush(); }

    // ========== UWP WORLD PROFILE ==========
    static class World {
        String name, uwp, hex, trade;
        int starportVal, size, atmo, hydro, pop, gov, law, tech;

        World(String uwp) {
            this.uwp = uwp.toUpperCase().trim();
            this.hex = "1809";
            this.name = genName(uwp);
            starportVal = "ABCDE".indexOf(this.uwp.charAt(0));
            size  = hexD(this.uwp.charAt(1));
            atmo  = hexD(this.uwp.charAt(2));
            hydro = hexD(this.uwp.charAt(3));
            pop   = hexD(this.uwp.charAt(4));
            gov   = hexD(this.uwp.charAt(5));
            law   = hexD(this.uwp.charAt(6));
            tech  = this.uwp.length() > 8 ? hexD(this.uwp.charAt(8)) : 8;
            trade = calcTrade();
        }

        static int hexD(char c) {
            if (c >= '0' && c <= '9') return c - '0';
            return c >= 'A' ? c - 'A' + 10 : 0;
        }

        static String genName(String uwp) {
            String[] p1 = {"Kar","Sol","Nova","Alta","Rim","San","Del","Vla","Ter","Ber"};
            String[] p2 = {"pora","tani","heim","nari","Prime","berg","nex","dis","world"};
            int h = Math.abs(uwp.hashCode());
            return p1[h % p1.length] + p2[(h/p1.length) % p2.length];
        }

        String calcTrade() {
            String t = "";
            if (atmo >= 4 && atmo <= 9 && hydro >= 4 && hydro <= 8 && pop >= 5 && pop <= 7) t += "Ag ";
            if (pop >= 9) t += "Hi ";
            if (pop <= 1) t += "Lo ";
            if (atmo >= 4 && hydro == 0) t += "De ";
            if (atmo >= 4 && atmo <= 9 && hydro >= 4) t += "Ga ";
            if (tech >= 9 && pop >= 6) t += "In ";
            return t.trim();
        }

        String starportName() {
            switch (uwp.charAt(0)) {
                case 'A': return "Class A (Excellent)"; case 'B': return "Class B (Good)";
                case 'C': return "Class C (Routine)";   case 'D': return "Class D (Poor)";
                case 'E': return "Class E (Frontier)";  default:  return "None";
            }
        }
        String atmoName() {
            switch (atmo) {
                case 0:  return "Vacuum";           case 1:  return "Trace";
                case 2:  return "Very Thin, Tainted"; case 3:  return "Very Thin";
                case 4:  return "Thin, Tainted";    case 5:  return "Thin";
                case 6:  return "Standard";         case 7:  return "Std, Tainted";
                case 8:  return "Dense";            case 9:  return "Dense, Tainted";
                case 10: return "Exotic";           case 11: return "Corrosive";
                case 12: return "Insidious";        default: return "Unknown";
            }
        }
        String govName() {
            switch (gov) {
                case 0:  return "No Government";           case 1:  return "Corporation";
                case 2:  return "Participatory Democracy"; case 3:  return "Oligarchy";
                case 4:  return "Representative Democracy"; case 5: return "Feudal Technocracy";
                case 6:  return "Captive Government";      case 7:  return "Balkanization";
                case 8:  return "Civil Service Bureaucracy"; case 9: return "Impersonal Bureaucracy";
                case 10: return "Charismatic Dictator";    case 11: return "Non-Charismatic Dictator";
                case 12: return "Charismatic Oligarchy";   case 13: return "Religious Dictatorship";
                default: return "Unknown";
            }
        }
        String popName() {
            switch (pop) {
                case 0:  return "Uninhabited";          case 1:  return "Tens";
                case 2:  return "Hundreds";             case 3:  return "Thousands";
                case 4:  return "Tens of Thousands";    case 5:  return "Hundreds of Thousands";
                case 6:  return "Millions";             case 7:  return "Tens of Millions";
                case 8:  return "Hundreds of Millions"; case 9:  return "Billions";
                case 10: return "Tens of Billions";     default: return "Unknown";
            }
        }
        String techName() {
            if (tech <= 1)  return "Primitive";
            if (tech <= 3)  return "Industrial";
            if (tech <= 5)  return "Mechanical";
            if (tech <= 7)  return "Nuclear";
            if (tech <= 9)  return "Early Space";
            if (tech <= 11) return "Early Stellar";
            if (tech <= 13) return "Average Stellar";
            if (tech <= 15) return "Imperial Standard";
            return "Ultra-Tech (TL" + tech + ")";
        }
    }

    // ========== NATION ==========
    static class Nation {
        String name, leader, title, ideology;
        int loyalty; // -100=Solomani, +100=Imperial
        int stability, military, economy, population;
        int pendCr = 0, pendTr = 0; // pending Imperial allocations
        List<String> events = new ArrayList<>();

        Nation(String name, String leader, String title, String ideology,
               int loyalty, int stability, int military, int economy, int pop) {
            this.name = name; this.leader = leader; this.title = title;
            this.ideology = ideology; this.loyalty = loyalty;
            this.stability = stability; this.military = military;
            this.economy = economy; this.population = pop;
        }

        String allegLabel() {
            if (loyalty >= 60) return "Imperial     ";
            if (loyalty >= 20) return "Pro-Imperial ";
            if (loyalty >= -20) return "Neutral      ";
            if (loyalty >= -60) return "Pro-Solomani ";
            return "Solomani     ";
        }

        char allegChar() {
            if (loyalty >= 60) return 'I';
            if (loyalty >= 20) return 'i';
            if (loyalty >= -20) return '?';
            if (loyalty >= -60) return 's';
            return 'S';
        }

        String allegColor() {
            if (loyalty >= 60) return C_GOLD;
            if (loyalty >= 20) return fg(200,180,50);
            if (loyalty >= -20) return C_NEUTRAL;
            if (loyalty >= -60) return fg(200,100,80);
            return C_SOLRED;
        }

        void resolve(int solCr, int solTr, Random rand) {
            events.clear();
            int impCr = pendCr, impTr = pendTr;
            pendCr = 0; pendTr = 0;

            int delta = 0;
            int crDiff = impCr - solCr;
            if (crDiff != 0) {
                delta += (int)(Math.signum(crDiff) * Math.min(15, Math.abs(crDiff) / 5.0));
                events.add(String.format("Economic influence: IMP %dMCr vs SOL %dMCr", impCr, solCr));
            }
            int trDiff = impTr - solTr;
            if (trDiff != 0) {
                delta += (int)(Math.signum(trDiff) * Math.min(20, Math.abs(trDiff)/3.0));
                int totalTr = impTr + solTr;
                if (totalTr > 30) {
                    int d = rand.nextInt(totalTr / 10 + 1);
                    stability = Math.max(0, stability - d);
                    if (d > 0) events.add("Military tensions destabilize region (-" + d + " stability)");
                }
                events.add(String.format("Troop presence: IMP %d bns vs SOL %d bns", impTr, solTr));
            }

            if (ideology.contains("Solomani")) delta -= 3;
            if (ideology.contains("Imperial")) delta += 3;

            double sf = 0.4 + (stability / 100.0) * 0.6;
            delta = (int)(delta * sf);

            // Random events
            int rng = rand.nextInt(15);
            if (rng == 0) {
                events.add("Political scandal! " + leader + "'s popularity falls.");
                stability = Math.max(0, stability - rand.nextInt(15));
                delta += (rand.nextBoolean() ? 1 : -1) * rand.nextInt(8);
            } else if (rng == 1 && economy > 50) {
                events.add("Economic boom increases government stability.");
                stability = Math.min(100, stability + rand.nextInt(10));
            } else if (rng == 2) {
                String dir = rand.nextBoolean() ? "Imperial" : "Solomani";
                events.add("Popular sentiment favors " + dir + " alignment.");
                delta += dir.equals("Imperial") ? rand.nextInt(6) : -rand.nextInt(6);
            } else if (rng == 3 && stability < 40) {
                events.add("Civil unrest! Protests against " + title + " " + leader + ".");
                stability = Math.max(0, stability - rand.nextInt(8));
            } else if (rng == 4) {
                events.add("Navy recon reports Solomani courier in system.");
                delta -= rand.nextInt(4);
            } else if (rng == 5) {
                events.add("Imperial megacorporate scouts offer trade deal.");
                delta += rand.nextInt(5);
            }

            loyalty = Math.max(-100, Math.min(100, loyalty + delta));
            if (delta != 0) {
                String dir = delta > 0 ? "Imperial" : "Solomani";
                events.add(String.format("Loyalty: %+d toward %s (now %+d)", delta, dir, loyalty));
            }
            economy = Math.max(0, Math.min(100, economy + (impCr + solCr > 10 ? rand.nextInt(5) : -rand.nextInt(3))));
        }

        int impScore()  { return (int)(population * (loyalty + 100) / 200.0); }
        int solScore()  { return population - impScore(); }
    }

    // ========== WORLD GENERATOR ==========
    static List<Nation> generateNations(World w, Random rand) {
        List<Nation> ns = new ArrayList<>();
        int count;
        if (w.gov == 7) count = 5 + rand.nextInt(4);
        else if (w.pop >= 8) count = 4 + rand.nextInt(3);
        else if (w.pop <= 3) count = 2 + rand.nextInt(2);
        else count = 3 + rand.nextInt(3);
        count = Math.min(count, 8);

        String[] solFirst = {"Marco","Elena","Carlos","Sofia","Rodrigo","Marta","Antonio","Isabella","Diego","Carmen"};
        String[] impFirst = {"Strephon","Arden","Norris","Seldrian","Dulinor","Vland","Helia","Krin","Trin"};
        String[] solLast  = {"Martez","Vega","Solis","Ramos","Torres","Delgado","Fuentes","Castillo","Mendoza"};
        String[] impLast  = {"Alkhalikoi","Megushari","Tukera","Hortalez","Ling","Dashwood","Olubusola","Astridi"};
        String[] neutLast = {"Smith","Chen","Okafor","Petrov","Yamamoto","al-Rashid","Kowalski"};

        int bias = rand.nextInt(40) - 20;

        for (int i = 0; i < count; i++) {
            int baseL;
            if (i == 0) baseL = 50 + bias;
            else if (i == 1) baseL = -80 + bias;
            else baseL = rand.nextInt(160) - 80 + bias;
            baseL = Math.max(-90, Math.min(90, baseL));
            int loy = baseL + rand.nextInt(20) - 10;

            boolean sol = loy < 0, neu = Math.abs(loy) < 25;
            String fn = neu ? (rand.nextBoolean() ? solFirst[rand.nextInt(solFirst.length)] : impFirst[rand.nextInt(impFirst.length)])
                           : (sol ? solFirst[rand.nextInt(solFirst.length)] : impFirst[rand.nextInt(impFirst.length)]);
            String ln = neu ? neutLast[rand.nextInt(neutLast.length)]
                           : (sol ? solLast[rand.nextInt(solLast.length)] : impLast[rand.nextInt(impLast.length)]);
            String leader = fn + " " + ln;
            String ideology = neu ? "Neutral/Pragmatist" : (sol ? "Solomani Cause" : "Imperial Loyalist");

            String[] titlesGov = {"Director","President","Chancellor","Technocrat-General","Governor","Warlord","Minister","El Presidente","Marshal","Grand Oligarch"};
            String title = titlesGov[w.gov % titlesGov.length];

            String[] solNat = {"Terran Commonwealth","Solomani Union","People's Republic","Free States","Democratic Federation","Southern Coalition"};
            String[] impNat = {"Imperial Domain","Archduchess Province","Noble House Alliance","Imperial Protectorate","Megacorporate Enclave","Imperial March"};
            String[] neuNat = {w.name + " Republic","Free City of Portam","Merchant Collective",w.name + " Alliance","Independent States"};

            String natName = neu ? neuNat[i % neuNat.length] : (sol ? solNat[i % solNat.length] : impNat[i % impNat.length]);

            int stab = Math.max(10, Math.min(90, 30 + rand.nextInt(50) + (w.tech >= 10 ? 10 : 0) + (w.gov == 7 ? -15 : 0)));
            int mil  = Math.max(10, Math.min(90, 20 + rand.nextInt(60) + (w.law >= 8 ? 10 : 0)));
            int eco  = Math.max(10, Math.min(90, 20 + rand.nextInt(60) + (w.tech >= 9 ? 15 : 0)));
            int pop  = 1 + rand.nextInt(Math.max(1, (int)Math.pow(2, Math.max(0, w.pop - 2))));

            ns.add(new Nation(natName, leader, title, ideology, loy, stab, mil, eco, pop));
        }
        Collections.shuffle(ns, rand);
        return ns;
    }

    // ========== GAME STATE ==========
    static World world;
    static List<Nation> nations;
    static int turn = 1, maxTurns = 20;
    static int impCr = 500, impTr = 30;
    static int solCr = 500, solTr = 30;
    static int globalTension = 0;
    static List<String> log = new ArrayList<>();
    static Random rand;
    static boolean gameOver = false;
    static boolean playerIsImp = true;  // true = player is Imperial, false = player is Solomani

    static int totalPop() { return nations.stream().mapToInt(n -> n.population).sum(); }
    static int impScore() { return nations.stream().mapToInt(Nation::impScore).sum(); }
    static double impPct() { return (double)impScore() / Math.max(1, totalPop()) * 100; }
    static double playerPct() { return playerIsImp ? impPct() : 100 - impPct(); }
    static int playerCr()  { return playerIsImp ? impCr : solCr; }
    static int playerTr()  { return playerIsImp ? impTr : solTr; }
    static String playerTag()  { return playerIsImp ? "[IMP]" : "[SOL]"; }
    static String aiTag()      { return playerIsImp ? "[SOL]" : "[IMP]"; }
    static String playerName() { return playerIsImp ? "Imperial" : "Solomani"; }
    static String aiName()     { return playerIsImp ? "Solomani" : "Imperial"; }

    static void addLog(String msg) {
        log.add(msg);
        if (log.size() > 500) log.remove(0);
    }

    // ========== UI STATE ==========
    static int selected = 0;
    static int screen = 0; // 0=nations, 1=map, 2=log, 3=intel
    static int logOff = 0;

    // ========== MAIN ==========
    public static void main(String[] args) throws Exception {
        String uwpArg = args.length > 0 ? args[0].toUpperCase().trim() : null;

        // Enable raw terminal on Unix
        boolean rawMode = enableRawMode();

        OUT.print(CLEAR);
        OUT.print(HIDE_CURSOR);
        flush();

        try {
            String uwp = uwpArg != null ? uwpArg : runSetup();
            if (uwp == null) return;

            // Faction selection
            Boolean chosenFaction = chooseFaction();
            if (chosenFaction == null) return;
            playerIsImp = chosenFaction;

            world = new World(uwp);
            rand  = new Random(System.currentTimeMillis());
            nations = generateNations(world, rand);

            if (playerIsImp) {
                addLog("=== IMPERIAL COMMAND BRIEFING ===");
                addLog("World: " + world.name + " (" + world.uwp + ") | Hex: " + world.hex);
                addLog("Mission: Secure " + world.name + " for the Third Imperium.");
                addLog("Defeat the Solomani Confederation's influence.");
            } else {
                addLog("=== SOLOMANI CONFEDERATION BRIEFING ===");
                addLog("World: " + world.name + " (" + world.uwp + ") | Hex: " + world.hex);
                addLog("Mission: Liberate " + world.name + " for the Solomani Cause.");
                addLog("Drive out the Imperial presence.");
            }
            addLog("Atmo: " + world.atmoName() + " | Pop: " + world.popName());
            addLog("Gov: " + world.govName() + " | TL: " + world.tech + " (" + world.techName() + ")");
            addLog("Trade: " + (world.trade.isEmpty() ? "None" : world.trade));
            addLog("Nations Generated: " + nations.size());
            addLog("Controls shown at bottom. [E] to end each turn.");

            runGameLoop(rawMode);
        } finally {
            OUT.print(SHOW_CURSOR);
            OUT.print(RESET);
            if (rawMode) disableRawMode();
            flush();
        }
    }

    /** Returns true for Imperial, false for Solomani, null for quit */
    static Boolean chooseFaction() throws Exception {
        int sel = 0;
        while (true) {
            OUT.print(CLEAR);
            fill(0, 0, 120, ' ', B_DBLUE, B_DBLUE);
            put(36, 2, "TRAVELLER: BALANCE OF POWER", C_YELLOW, B_DBLUE);
            put(40, 3, "CHOOSE YOUR ALLEGIANCE", C_CYAN, B_DBLUE);
            put(38, 4, "\u2550".repeat(44), C_GRAY, B_DBLUE);

            // Imperial box
            String ib = sel == 0 ? B_MBLUE : B_DBLUE;
            String ifc = sel == 0 ? C_YELLOW : C_GOLD;
            put(20, 6,  "\u2554" + "\u2550".repeat(24) + "\u2557", ifc, ib);
            put(20, 7,  "\u2551   THIRD IMPERIUM        \u2551", ifc, ib);
            put(20, 8,  "\u2551   \u2605 Imperial Loyalist   \u2551", sel==0?C_WHITE:C_GRAY, ib);
            put(20, 9,  "\u2551                          \u2551", ifc, ib);
            put(20, 10, "\u2551  Defend the Imperium     \u2551", sel==0?C_WHITE:C_GRAY, ib);
            put(20, 11, "\u2551  Reach 80% control       \u2551", sel==0?C_WHITE:C_GRAY, ib);
            put(20, 12, "\u2551  to win                  \u2551", sel==0?C_WHITE:C_GRAY, ib);
            put(20, 13, "\u255a" + "\u2550".repeat(24) + "\u255d", ifc, ib);

            // Solomani box
            String sb2 = sel == 1 ? fg(100,0,0) + bg(100,0,0) : B_DBLUE;
            String sfc = sel == 1 ? fg(255,100,100) : C_SOLRED;
            put(76, 6,  "\u2554" + "\u2550".repeat(24) + "\u2557", sfc, sel==1?B_BLACK:B_DBLUE);
            put(76, 7,  "\u2551  SOLOMANI CONFED.       \u2551", sfc, sel==1?B_BLACK:B_DBLUE);
            put(76, 8,  "\u2551  \u2605 Solomani Cause       \u2551", sel==1?C_WHITE:C_GRAY, sel==1?B_BLACK:B_DBLUE);
            put(76, 9,  "\u2551                          \u2551", sfc, sel==1?B_BLACK:B_DBLUE);
            put(76, 10, "\u2551  Liberate the worlds     \u2551", sel==1?C_WHITE:C_GRAY, sel==1?B_BLACK:B_DBLUE);
            put(76, 11, "\u2551  Reduce IMP to 20%       \u2551", sel==1?C_WHITE:C_GRAY, sel==1?B_BLACK:B_DBLUE);
            put(76, 12, "\u2551  or less to win          \u2551", sel==1?C_WHITE:C_GRAY, sel==1?B_BLACK:B_DBLUE);
            put(76, 13, "\u255a" + "\u2550".repeat(24) + "\u255d", sfc, sel==1?B_BLACK:B_DBLUE);

            put(sel == 0 ? 19 : 75, 9, "\u25ba", C_WHITE, B_DBLUE);

            put(36, 15, "\u2190 \u2192  Select    [Enter] Confirm    [Esc/Q] Quit", C_WHITE, B_DBLUE);
            flush();

            String key = readKey();
            if (key == null || key.equalsIgnoreCase("q") || key.equals("\033")) return null;
            if (key.equals("\033[D") || key.equals("\033[A")) sel = 0;
            if (key.equals("\033[C") || key.equals("\033[B")) sel = 1;
            if (key.equals("1") || key.equalsIgnoreCase("i")) sel = 0;
            if (key.equals("2") || key.equalsIgnoreCase("s")) sel = 1;
            if (key.equals("\n") || key.equals("\r")) return sel == 0;
        }
    }

    static String runSetup() throws Exception {
        String[] examples = {"B867974-B","A785976-D","C554732-A","B544876-B","A998987-F"};
        String[] exNames  = {"Garden World (Rich, Ga, standard atmo, 60% water)",
                              "High-Tech Populous World (dense, billions, TL-13)",
                              "Agricultural Colony (thin, moderate pop, TL-10)",
                              "Industrial World (standard, millions, TL-11)",
                              "Dense Atmosphere Hi-Tech (TL-15, billions)"};
        int sel = 0;
        String custom = "";
        String err = "";

        while (true) {
            OUT.print(CLEAR);
            drawSetupScreen(examples, exNames, sel, custom, err);
            flush();

            String line = readKey();
            if (line == null || line.equals("q") || line.equals("Q")) return null;

            if (line.equals("\033[A")) sel = Math.max(0, sel - 1);        // Up
            else if (line.equals("\033[B")) sel = Math.min(examples.length-1, sel+1); // Down
            else if (line.equals("\n") || line.equals("\r")) {
                String cand = custom.isEmpty() ? examples[sel] : custom.toUpperCase().trim();
                if (isValidUWP(cand)) return cand;
                err = "Invalid UWP! Format: SAAHPGL-T  (e.g., B867974-B)";
            } else if (line.equals("\033")) {
                return null;
            } else if (line.equals("\u007f") || line.equals("\b")) {
                if (!custom.isEmpty()) custom = custom.substring(0, custom.length() - 1);
            } else if (line.length() == 1) {
                char c = Character.toUpperCase(line.charAt(0));
                if (custom.length() == 7 && c != '-') { custom += "-"; }
                if (custom.length() < 9 && (Character.isLetterOrDigit(c) || c == '-'))
                    custom += c;
                err = "";
            }
        }
    }

    static void drawSetupScreen(String[] ex, String[] exNames, int sel, String custom, String err) {
        int w = 120;
        // Header
        fill(0, 0, w, ' ', B_MBLUE, B_MBLUE);
        put(2, 0, " TRAVELLER: BALANCE OF POWER  \u2503  Solomani Rim  \u2503  Mission Setup ", C_YELLOW, B_MBLUE);

        // Box
        put(4, 2, "\u2554" + "\u2550".repeat(70) + "\u2557", C_CYAN, B_DBLUE);
        put(4, 3, "\u2551  ENTER MONGOOSE TRAVELLER v2 UNIVERSAL WORLD PROFILE (UWP)" + " ".repeat(10) + "\u2551", C_YELLOW, B_DBLUE);
        put(4, 4, "\u255a" + "\u2550".repeat(70) + "\u255d", C_CYAN, B_DBLUE);

        put(4,  5, "Format: SAAHPGL-T  where each digit is a hexadecimal value (0-9, A-F)", C_WHITE, B_DBLUE);
        put(4,  6, "  S = Starport quality:   A=Excellent  B=Good  C=Routine  D=Poor  E=Frontier  X=None", C_GRAY, B_DBLUE);
        put(4,  7, "  A = Size:               0=Asteroid  1-2=Small  5-7=Medium  8-A=Large", C_GRAY, B_DBLUE);
        put(4,  8, "  A = Atmosphere:         0=None  3=Very Thin  6=Standard  8=Dense  C=Insidious", C_GRAY, B_DBLUE);
        put(4,  9, "  H = Hydrographics:      0=Desert  5=50% Water  A=Water World", C_GRAY, B_DBLUE);
        put(4, 10, "  P = Population:         0=None  3=Thousands  6=Millions  9=Billions", C_GRAY, B_DBLUE);
        put(4, 11, "  G = Government:         0=No Gov  4=Democracy  7=Balkanized  A=Dictator", C_GRAY, B_DBLUE);
        put(4, 12, "  L = Law Level:          0=No Law  3=Light  6=Moderate  9=High  C=Extreme", C_GRAY, B_DBLUE);
        put(4, 13, "  T = Tech Level:         0=Stone Age  7=Nuclear  A=Early Space  F=Ultra-Tech", C_GRAY, B_DBLUE);
        put(4, 14, "Example: B  8  6  7  9  7  4  -  B", C_CYAN, B_DBLUE);
        put(4, 15, "         \u2514Good  \u2514Large \u2514Std \u2514Most water\u2514Billions\u2514Balkanized\u2514Mod\u2514TL-11", C_DGRAY, B_DBLUE);

        put(4, 17, "QUICK SELECT (Up/Down, Enter):", C_YELLOW, B_DBLUE);
        for (int i = 0; i < ex.length; i++) {
            boolean active = i == sel;
            String marker = active ? " \u25ba " : "   ";
            put(4, 18+i, marker + ex[i] + "  " + exNames[i] + " ".repeat(Math.max(0, 60 - exNames[i].length())),
                active ? C_WHITE : C_GRAY, active ? B_MBLUE : B_DBLUE);
        }

        put(4, 24, "Or type a custom UWP below (type directly, hyphen auto-inserts):", C_WHITE, B_DBLUE);
        put(4, 25, "\u250c" + "\u2500".repeat(12) + "\u2510", C_CYAN, B_DBLUE);
        put(4, 26, "\u2502 " + pad(custom + "_", 10) + "\u2502", C_YELLOW, B_DBLUE);
        put(4, 27, "\u2514" + "\u2500".repeat(12) + "\u2518", C_CYAN, B_DBLUE);
        put(4, 29, "[Enter] Use selected/typed UWP    [Esc/Q] Quit", C_GREEN, B_DBLUE);

        if (!err.isEmpty()) put(4, 31, "! " + err, C_RED, B_DBLUE);
    }

    static void runGameLoop(boolean rawMode) throws Exception {
        while (true) {
            drawGame();
            flush();

            if (gameOver) {
                drawGameOver();
                flush();
                readKey();
                return;
            }

            String key = readKey();
            if (key == null || key.equalsIgnoreCase("q")) return;

            handleKey(key);
        }
    }

    static void handleKey(String key) throws Exception {
        if (key.equals("\033[A")) { // Up
            if (screen == 2) logOff = Math.max(0, logOff - 1);
            else selected = Math.max(0, selected - 1);
        } else if (key.equals("\033[B")) { // Down
            if (screen == 2) logOff = Math.min(Math.max(0, log.size()-20), logOff+1);
            else selected = Math.min(nations.size()-1, selected+1);
        } else if (key.equals("\033[5~")) { logOff = Math.max(0, logOff-10);
        } else if (key.equals("\033[6~")) { logOff = Math.min(Math.max(0, log.size()-20), logOff+10);
        } else if (key.equals("1")) { screen = 0;
        } else if (key.equals("2")) { screen = 1;
        } else if (key.equals("3")) { screen = 2;
        } else if (key.equals("4")) { screen = 3;
        } else if (key.equalsIgnoreCase("c")) { promptCredits();
        } else if (key.equalsIgnoreCase("t")) { promptTroops();
        } else if (key.equalsIgnoreCase("r")) {
            if (selected < nations.size()) {
                int r = Math.min(nations.get(selected).pendCr, 20);
                nations.get(selected).pendCr -= r;
            }
        } else if (key.equalsIgnoreCase("u")) {
            if (selected < nations.size()) {
                int r = Math.min(nations.get(selected).pendTr, 5);
                nations.get(selected).pendTr -= r;
            }
        } else if (key.equalsIgnoreCase("e")) { endTurn();
        }
    }

    static void promptCredits() throws Exception {
        if (selected >= nations.size()) return;
        Nation n = nations.get(selected);
        int avail = playerCr() - nations.stream().mapToInt(x -> x.pendCr).sum();
        showInputPrompt("Allocate credits to " + n.name + " [available: " + avail + "MCr, 0=cancel]: ");
        String s = readLine();
        try {
            int amt = Integer.parseInt(s.trim());
            if (amt > 0) {
                if (nations.stream().mapToInt(x -> x.pendCr).sum() + amt <= playerCr()) n.pendCr += amt;
            }
        } catch (Exception ignored) {}
    }

    static void promptTroops() throws Exception {
        if (selected >= nations.size()) return;
        Nation n = nations.get(selected);
        int avail = playerTr() - nations.stream().mapToInt(x -> x.pendTr).sum();
        showInputPrompt("Deploy troops to " + n.name + " [available: " + avail + " bns, 0=cancel]: ");
        String s = readLine();
        try {
            int amt = Integer.parseInt(s.trim());
            if (amt > 0) {
                if (nations.stream().mapToInt(x -> x.pendTr).sum() + amt <= playerTr()) n.pendTr += amt;
            }
        } catch (Exception ignored) {}
    }

    static void showInputPrompt(String msg) {
        put(0, 38, " ".repeat(119), B_MBLUE, B_MBLUE);
        put(0, 38, msg, C_WHITE, B_MBLUE);
        flush();
    }

    static void endTurn() {
        addLog("--- TURN " + turn + " RESOLUTION ---");

        // AI allocates for the opposing faction
        int[] aiAllocCr = new int[nations.size()];
        int[] aiAllocTr = new int[nations.size()];
        int aiCrLeft = playerIsImp ? solCr : impCr;
        int aiTrLeft = playerIsImp ? solTr : impTr;

        // AI priorities: counter player and focus on contested nations
        List<Integer> prio = new ArrayList<>();
        for (int i = 0; i < nations.size(); i++) prio.add(i);
        // AI targets nations drifting toward player's side
        prio.sort((a,b) -> {
            int scoreA = (playerIsImp ? -nations.get(a).loyalty : nations.get(a).loyalty) + nations.get(a).pendTr*2;
            int scoreB = (playerIsImp ? -nations.get(b).loyalty : nations.get(b).loyalty) + nations.get(b).pendTr*2;
            return Integer.compare(scoreB, scoreA);
        });

        for (int idx : prio) {
            if (aiCrLeft <= 0 && aiTrLeft <= 0) break;
            Nation n = nations.get(idx);
            int cAlloc = Math.min(aiCrLeft, 20 + rand.nextInt(25));
            int tAlloc = Math.min(aiTrLeft, rand.nextInt(6));
            if (n.pendTr > 0) tAlloc = Math.min(aiTrLeft, n.pendTr + rand.nextInt(4));
            boolean aiLocked = playerIsImp ? n.loyalty < -70 : n.loyalty > 70;
            if (aiLocked) { cAlloc = Math.min(8, cAlloc); tAlloc = 0; }
            aiAllocCr[idx] = cAlloc; aiAllocTr[idx] = tAlloc;
            aiCrLeft -= cAlloc; aiTrLeft -= tAlloc;
        }

        // Resolve nations
        for (int i = 0; i < nations.size(); i++) {
            Nation n = nations.get(i);
            int myPlayerCr = n.pendCr, myPlayerTr = n.pendTr;
            int myAiCr = aiAllocCr[i], myAiTr = aiAllocTr[i];

            int myImpCr, myImpTr, mySolCr, mySolTr;
            if (playerIsImp) {
                myImpCr = myPlayerCr; myImpTr = myPlayerTr;
                mySolCr = myAiCr;    mySolTr = myAiTr;
            } else {
                mySolCr = myPlayerCr; mySolTr = myPlayerTr;
                myImpCr = myAiCr;     myImpTr = myAiTr;
            }

            if (myPlayerCr > 0 || myPlayerTr > 0)
                addLog(playerTag() + " -> " + truncL(n.name, 18) + ": " + myPlayerCr + "MCr, " + myPlayerTr + " bns");
            if (myAiCr > 0 || myAiTr > 0)
                addLog(aiTag() + " -> " + truncL(n.name, 18) + ": " + myAiCr + "MCr, " + myAiTr + " bns");

            n.resolve(mySolCr, mySolTr, rand);
            for (String ev : n.events)
                addLog("  [" + truncL(n.name, 12) + "] " + ev);
        }

        // Replenish
        double pct = impPct() / 100.0;
        impCr = 200 + (int)(pct * 300);
        solCr = 200 + (int)((1-pct) * 300);
        impTr = 20 + (int)(pct * 20);
        solTr = 20 + (int)((1-pct) * 20);

        globalTension = Math.max(0, Math.min(100, globalTension + (nations.stream().mapToInt(n->n.pendTr).sum() > 15 ? 5 : -2)));

        addLog(String.format("New resources: %dMCr, %d troops (%s) | Control: %.1f%% (%s)",
            playerCr(), playerTr(), playerName(), playerPct(), playerName()));

        turn++;
        if (turn > maxTurns || impPct() >= 80 || impPct() <= 20) gameOver = true;

        logOff = Math.max(0, log.size() - 20);
    }

    // ========== DRAWING ==========
    static void drawGame() {
        OUT.print(CLEAR);

        // Title bar
        fill(0, 0, 120, ' ', B_MBLUE, B_MBLUE);
        put(1, 0, "TRAVELLER: BALANCE OF POWER  \u2503  " + world.name + " [" + world.uwp + "]" +
            "  \u2503  Turn " + turn + "/" + maxTurns + "  \u2503  Hex " + world.hex, C_YELLOW, B_MBLUE);

        // Tab bar
        fill(0, 1, 120, ' ', B_DGRAY, B_DGRAY);
        String[] tabs = {"[1]Nations","[2]Map","[3]Log","[4]Intel"};
        int tx = 1;
        for (int i = 0; i < tabs.length; i++) {
            boolean active = screen == i;
            put(tx, 1, " " + tabs[i] + " ", active ? C_YELLOW : C_GRAY, active ? B_MBLUE : B_DGRAY);
            tx += tabs[i].length() + 3;
        }

        // Resource bar
        fill(0, 2, 120, ' ', B_DGRAY, B_DGRAY);
        int pendCrTot = nations.stream().mapToInt(n->n.pendCr).sum();
        int pendTrTot = nations.stream().mapToInt(n->n.pendTr).sum();
        String pTag = playerName().substring(0,3).toUpperCase();
        String aTag = aiName().substring(0,3).toUpperCase();
        String pColor = playerIsImp ? C_GOLD : C_SOLRED;
        String aColor = playerIsImp ? C_SOLRED : C_GOLD;
        put(1, 2, "\u2503 " + pTag + "(YOU): " + playerCr() + "MCr (" + (playerCr()-pendCrTot) + " free)  Troops: " + playerTr() + " (" + (playerTr()-pendTrTot) + " free)  \u2503", pColor, B_DGRAY);

        double pct = impPct();
        int barW = 30, impBarLen = (int)(pct * barW / 100.0);
        put(70, 2, "SOL[", C_SOLRED, B_DGRAY);
        for (int i = 0; i < barW; i++)
            put(74+i, 2, "\u2588", i < impBarLen ? C_GOLD : C_SOLRED, B_DGRAY);
        put(74+barW, 2, "]IMP", C_GOLD, B_DGRAY);
        put(78+barW, 2, String.format(" %.0f%% (%s)", playerPct(), pTag), pColor, B_DGRAY);
        put(92+barW, 2, "  " + aTag + ": " + (playerIsImp ? solCr : impCr) + "MCr", aColor, B_DGRAY);

        // Content
        switch (screen) {
            case 0: drawNations(); break;
            case 1: drawMap();     break;
            case 2: drawLog();     break;
            case 3: drawIntel();   break;
        }

        // Control panel
        fill(0, 34, 120, '\u2500', C_CYAN, B_DBLUE);
        fill(0, 35, 120, ' ', B_DGRAY, B_DGRAY);
        fill(0, 36, 120, ' ', B_DGRAY, B_DGRAY);
        fill(0, 37, 120, ' ', B_DGRAY, B_DGRAY);

        if (selected < nations.size()) {
            Nation n = nations.get(selected);
            put(1, 35, "SELECTED: " + truncL(n.name, 28), C_YELLOW, B_DGRAY);
            put(1, 36, n.title + " " + n.leader, C_CYAN, B_DGRAY);
            put(1, 37, n.allegLabel() + " (" + n.loyalty + ")", n.allegColor(), B_DGRAY);
        }

        put(35, 35, "[C] Add Credits  [R] Remove Credits", C_WHITE, B_DGRAY);
        put(35, 36, "[T] Add Troops   [U] Remove Troops", C_WHITE, B_DGRAY);
        put(35, 37, "[E] End Turn   [1-4] Views   [Q] Quit", C_GREEN, B_DGRAY);

        put(80, 35, playerName().toUpperCase() + " (YOU) Control: " + String.format("%.1f%%", playerPct()), playerIsImp ? C_GOLD : C_SOLRED, B_DGRAY);
        put(80, 36, "Need 80% to win. Above 20% to not lose.", C_GRAY, B_DGRAY);
        put(80, 37, "Tension: " + globalTension + "/100", globalTension > 70 ? C_RED : C_GRAY, B_DGRAY);

        // Status
        fill(0, 38, 120, ' ', B_MBLUE, B_MBLUE);
        put(1, 38, "Use arrow keys to select nation. Allocate resources. [E] to end turn.", C_WHITE, B_MBLUE);
    }

    static void drawNations() {
        // List panel
        drawBox(0, 3, 38, 31, "NATIONS", C_CYAN);
        for (int i = 0; i < nations.size() && i < 29; i++) {
            Nation n = nations.get(i);
            boolean sel = i == selected;
            String bg = sel ? B_MBLUE : B_DBLUE;
            fill(1, 4+i, 36, ' ', bg, bg);
            put(1, 4+i, String.valueOf(n.allegChar()), n.allegColor(), bg);
            put(3, 4+i, truncL(n.name, 17), sel ? C_YELLOW : C_WHITE, bg);

            // Mini loyalty bar
            int loy = n.loyalty, barLen = Math.abs(loy) / 10;
            put(21, 4+i, "[", C_GRAY, bg);
            for (int b = 0; b < 10; b++) {
                boolean filled = loy > 0 ? b < barLen : b >= (10 - barLen);
                put(22+b, 4+i, "\u2588", filled ? n.allegColor() : C_DGRAY, bg);
            }
            put(32, 4+i, "]", C_GRAY, bg);
            if (n.pendCr > 0 || n.pendTr > 0)
                put(34, 4+i, "\u25cf", C_GREEN, bg);
        }

        // Detail panel
        drawBox(38, 3, 82, 31, "NATION DETAIL", C_CYAN);
        if (selected < nations.size()) {
            Nation n = nations.get(selected);
            int x = 39, y = 4;
            put(x, y++, truncL(n.name, 78), C_YELLOW, B_DBLUE);
            put(x, y++, n.title + " " + n.leader, C_CYAN, B_DBLUE);
            put(x, y++, "Ideology: " + n.ideology, C_WHITE, B_DBLUE);
            y++;
            put(x, y++, "Allegiance: " + n.allegLabel() + " (" + (n.loyalty > 0 ? "+" : "") + n.loyalty + ")", n.allegColor(), B_DBLUE);
            statBar(x, y++, "Stability", n.stability);
            statBar(x, y++, "Military ", n.military);
            statBar(x, y++, "Economy  ", n.economy);
            y++;
            put(x, y++, "Population: " + n.population + "M", C_WHITE, B_DBLUE);
            put(x, y++, "Imperial: " + n.impScore() + "M  Solomani: " + n.solScore() + "M", C_GRAY, B_DBLUE);
            y++;
            put(x, y++, "THIS TURN ORDERS:", C_YELLOW, B_DBLUE);
            put(x, y++, "  Credits: " + n.pendCr + " MCr", n.pendCr > 0 ? C_GREEN : C_GRAY, B_DBLUE);
            put(x, y++, "  Troops:  " + n.pendTr + " battalions", n.pendTr > 0 ? C_GREEN : C_GRAY, B_DBLUE);
            y++;
            put(x, y++, "LAST TURN EVENTS:", C_YELLOW, B_DBLUE);
            for (String ev : n.events) {
                if (y >= 33) break;
                put(x, y++, "  " + truncL(ev, 76), C_GRAY, B_DBLUE);
            }
        }
    }

    static void statBar(int x, int y, String label, int val) {
        put(x, y, label, C_GRAY, B_DBLUE);
        put(x+10, y, "[", C_GRAY, B_DBLUE);
        int filled = val / 5;
        for (int i = 0; i < 20; i++) {
            String col = i < filled ?
                (val > 66 ? C_GREEN : (val > 33 ? C_YELLOW : C_RED)) : C_DGRAY;
            put(x+11+i, y, "\u2588", col, B_DBLUE);
        }
        put(x+31, y, "] " + String.format("%3d", val), C_WHITE, B_DBLUE);
    }

    static void drawMap() {
        drawBox(0, 3, 120, 31, "WORLD MAP: " + world.name + " SUBSECTOR", C_CYAN);
        int x = 1, y = 4;

        // World data
        put(x, y++, "UWP: " + world.uwp + "  Trade: " + (world.trade.isEmpty()?"None":world.trade), C_YELLOW, B_DBLUE);
        put(x, y++, "Starport  : " + world.starportName(), C_WHITE, B_DBLUE);
        put(x, y++, "Atmosphere: " + world.atmoName(), C_WHITE, B_DBLUE);
        put(x, y++, "Population: " + world.popName(), C_WHITE, B_DBLUE);
        put(x, y++, "Government: " + world.govName(), C_WHITE, B_DBLUE);
        put(x, y++, "Law Level : " + world.law, C_WHITE, B_DBLUE);
        put(x, y++, "Tech Level: " + world.tech + " (" + world.techName() + ")", C_WHITE, B_DBLUE);

        y++;
        put(x, y++, "=== ALLEGIANCE MAP ===", C_YELLOW, B_DBLUE);
        put(x, y++, "Nation                        Leader               Allegiance      Loyalty Stab Mil  Eco", C_CYAN, B_DBLUE);
        put(x, y++, "\u2500".repeat(90), C_GRAY, B_DBLUE);
        for (Nation n : nations) {
            if (y >= 33) break;
            String row = String.format("%-30s %-20s %-14s %+4d  %3d  %3d  %3d",
                truncL(n.name,30), truncL(n.leader,20), n.allegLabel().trim(), n.loyalty, n.stability, n.military, n.economy);
            put(x, y++, row, n.allegColor(), B_DBLUE);
        }

        // Hex grid (right side)
        put(70, 4, "SUBSECTOR HEX MAP", C_YELLOW, B_DBLUE);
        drawHexGrid(70, 5);
    }

    static void drawHexGrid(int ox, int oy) {
        // Draw a 5x4 hex grid
        for (int col = 0; col < 5; col++) {
            for (int row = 0; row < 4; row++) {
                int px = ox + col * 10;
                int py = oy + row * 5 + (col % 2 == 1 ? 2 : 0);
                boolean cur = (col == 2 && row == 1);
                boolean has = cur || (new Random((col*31L+row*7)).nextInt(3) > 0);
                drawHex(px, py, cur, has, col, row);
            }
        }
    }

    static void drawHex(int px, int py, boolean cur, boolean has, int col, int row) {
        if (py + 4 > 33) return;
        String fc = cur ? C_YELLOW : (has ? C_CYAN : C_DGRAY);
        String hexId = String.format("%02d%02d", col+1, row+1);
        put(px, py,   "  +------+", fc, B_DBLUE);
        put(px, py+1, " /        \\", fc, B_DBLUE);
        if (cur) {
            put(px, py+2, "|  \u2605 " + world.uwp.substring(0,4) + "  |", C_YELLOW, B_DBLUE);
        } else if (has) {
            char wc = (col+row)%2==0 ? '\u25cf' : '\u25c6';
            put(px, py+2, "|    " + wc + "     |", fc, B_DBLUE);
        } else {
            put(px, py+2, "|          |", fc, B_DBLUE);
        }
        put(px, py+3, " \\        /", fc, B_DBLUE);
        put(px, py+4, "  +------+", fc, B_DBLUE);
        put(px+4, py+4, hexId, cur ? C_GREEN : C_GRAY, B_DBLUE);
    }

    static void drawLog() {
        drawBox(0, 3, 120, 31, "IMPERIAL COMMUNIQUE LOG  [PgUp/PgDn to scroll]", C_CYAN);
        int visible = 29;
        int start = Math.max(0, Math.min(logOff, log.size() - visible));
        for (int i = 0; i < visible && start+i < log.size(); i++) {
            String line = log.get(start+i);
            String col = C_WHITE;
            if (line.startsWith("===")) col = C_YELLOW;
            else if (line.startsWith("[IMP]")) col = C_GOLD;
            else if (line.startsWith("[SOL]")) col = C_SOLRED;
            else if (line.startsWith("---")) col = C_CYAN;
            else if (line.contains("VICTORY")) col = C_GREEN;
            put(1, 4+i, truncL(line, 118), col, B_DBLUE);
        }
        put(90, 3, " [" + (start+1) + "-" + Math.min(start+visible, log.size()) + "/" + log.size() + "] ", C_GRAY, B_DBLUE);
    }

    static void drawIntel() {
        drawBox(0, 3, 120, 31, "INTELLIGENCE BRIEFING", C_CYAN);
        int x = 1, y = 4;
        double pct = impPct();

        put(x, y++, "WORLD OVERVIEW: " + world.name + "  UWP: " + world.uwp + "  Trade: " + world.trade, C_YELLOW, B_DBLUE);
        put(x, y++, "Sector: Solomani Rim Adjacent  Hex: " + world.hex + "  Strategic Value: CRITICAL", C_WHITE, B_DBLUE);
        y++;
        put(x, y++, "STRATEGIC BALANCE:", C_YELLOW, B_DBLUE);
        put(x, y++, "  Imperial Control  : " + String.format("%.1f%%", pct) + " (" + impScore() + "M citizens)", C_GOLD, B_DBLUE);
        put(x, y++, "  Solomani Control  : " + String.format("%.1f%%", 100-pct) + " (" + (totalPop()-impScore()) + "M citizens)", C_SOLRED, B_DBLUE);
        put(x, y++, "  Global Tension    : " + globalTension + "/100" + (globalTension > 60?" [CRITICAL]":" [Stable]"), C_RED, B_DBLUE);
        put(x, y++, "  Turn Progression  : " + turn + " / " + maxTurns + " turns remaining", C_GRAY, B_DBLUE);
        y++;

        put(x, y++, "VICTORY CONDITIONS:", C_YELLOW, B_DBLUE);
        put(x, y++, "  Imperial Victory: Achieve 80%+ population control", C_GOLD, B_DBLUE);
        put(x, y++, "  Solomani Victory: Reduce Imperial control to 20% or below", C_SOLRED, B_DBLUE);
        put(x, y++, "  Draw: Neither side achieves majority after " + maxTurns + " turns", C_GRAY, B_DBLUE);
        y++;

        put(x, y++, "NATION INTELLIGENCE TABLE:", C_YELLOW, B_DBLUE);
        String hdr = String.format("  %-28s %-18s %-16s %+5s %4s %4s %4s",
            "Nation", "Leader", "Allegiance", "Loy", "Stab","Mil","Eco");
        put(x, y++, hdr, C_CYAN, B_DBLUE);
        put(x, y++, "  " + "\u2500".repeat(86), C_GRAY, B_DBLUE);

        for (Nation n : nations) {
            if (y >= 33) break;
            String row = String.format("  %-28s %-18s %-16s %+5d %4d %4d %4d",
                truncL(n.name,28), truncL(n.leader,18), n.allegLabel().trim(),
                n.loyalty, n.stability, n.military, n.economy);
            put(x, y++, row, n.allegColor(), B_DBLUE);
        }

        y++;
        put(x, y++, "YOUR RESOURCES THIS TURN:", C_YELLOW, B_DBLUE);
        String pCol2 = playerIsImp ? C_GOLD : C_SOLRED;
        String aCol2 = playerIsImp ? C_SOLRED : C_GOLD;
        put(x, y++, "  " + playerName() + " (YOU): " + playerCr() + " MCr, " + playerTr() + " battalions", pCol2, B_DBLUE);
        put(x, y++, "  " + aiName() + " (AI):  " + (playerIsImp ? solCr : impCr) + " MCr (est), " + (playerIsImp ? solTr : impTr) + " bns (est)", aCol2, B_DBLUE);
    }

    static void drawBox(int x, int y, int w, int h, String title, String fc) {
        put(x, y, "\u2554" + "\u2550".repeat(w-2) + "\u2557", fc, B_DBLUE);
        if (title != null)
            put(x+2, y, " " + title + " ", C_WHITE, B_DBLUE);
        for (int i = y+1; i < y+h-1; i++) {
            put(x, i, "\u2551", fc, B_DBLUE);
            put(x+w-1, i, "\u2551", fc, B_DBLUE);
        }
        put(x, y+h-1, "\u255a" + "\u2550".repeat(w-2) + "\u255d", fc, B_DBLUE);
    }

    static void drawGameOver() {
        OUT.print(CLEAR);
        fill(0, 0, 120, ' ', B_DBLUE, B_DBLUE);
        double pct = impPct();
        boolean impWin = pct >= 80 || (pct > 50 && turn > maxTurns);
        boolean playerWon = playerIsImp == impWin;
        String wc = impWin ? C_GOLD : C_SOLRED;
        String rc = playerWon ? C_GREEN : C_RED;
        String result = impWin ? "IMPERIAL VICTORY! " + world.name + " secured for the Third Imperium!"
                               : "SOLOMANI VICTORY! " + world.name + " joins the Confederation!";
        int cy = 10;
        put(20, cy,   "\u2554" + "\u2550".repeat(80) + "\u2557", wc, B_DBLUE);
        put(20, cy+1, "\u2551" + " ".repeat(80) + "\u2551", wc, B_DBLUE);
        put(20, cy+2, "\u2551" + pad("G A M E   O V E R", 80) + "\u2551", C_YELLOW, B_DBLUE);
        put(20, cy+3, "\u2551" + " ".repeat(80) + "\u2551", wc, B_DBLUE);
        put(20, cy+4, "\u2551" + pad(result, 80) + "\u2551", wc, B_DBLUE);
        put(20, cy+5, "\u2551" + " ".repeat(80) + "\u2551", wc, B_DBLUE);
        String playerResult = playerWon ? ">>> YOU WIN, COMMANDER! <<<" : ">>> DEFEAT. The enemy has prevailed. <<<";
        put(20, cy+6, "\u2551" + pad(playerResult, 80) + "\u2551", rc, B_DBLUE);
        put(20, cy+7, "\u2551" + " ".repeat(80) + "\u2551", wc, B_DBLUE);
        put(20, cy+8, "\u2551" + pad("Playing as: " + playerName() + "  |  Imperial Control: " + String.format("%.1f%%", pct) + " after " + (turn-1) + " turns", 80) + "\u2551", C_WHITE, B_DBLUE);
        put(20, cy+9, "\u2551" + " ".repeat(80) + "\u2551", wc, B_DBLUE);
        put(20, cy+10, "\u255a" + "\u2550".repeat(80) + "\u255d", wc, B_DBLUE);
        put(30, cy+12, "Press any key to exit...", C_WHITE, B_DBLUE);
    }

    // ========== UTILITIES ==========
    static String truncL(String s, int len) {
        if (s == null) return "";
        return s.length() > len ? s.substring(0, len-1) + "\u2026" : s;
    }

    static String pad(String s, int len) {
        if (s.length() >= len) return s.substring(0, len);
        int l = (len - s.length()) / 2, r = len - s.length() - l;
        return " ".repeat(l) + s + " ".repeat(r);
    }

    static boolean isValidUWP(String u) {
        if (u == null || u.length() != 9) return false;
        if (u.charAt(7) != '-') return false;
        if (!"ABCDEX".contains(String.valueOf(u.charAt(0)))) return false;
        for (int i = 1; i < 7; i++) {
            char c = u.charAt(i);
            if (!Character.isDigit(c) && !(c >= 'A' && c <= 'F')) return false;
        }
        char t = u.charAt(8);
        return Character.isDigit(t) || (t >= 'A' && t <= 'G');
    }

    // ========== RAW TERMINAL INPUT ==========
    static Process sttyProc = null;

    static boolean enableRawMode() {
        try {
            Runtime.getRuntime().exec(new String[]{"stty", "-F", "/dev/tty", "raw", "-echo"}).waitFor();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static void disableRawMode() {
        try {
            Runtime.getRuntime().exec(new String[]{"stty", "-F", "/dev/tty", "cooked", "echo"}).waitFor();
        } catch (Exception ignored) {}
    }

    static String readKey() throws Exception {
        // Try to read a keypress including escape sequences
        InputStream raw;
        try {
            raw = new FileInputStream("/dev/tty");
        } catch (Exception e) {
            // Fallback for non-unix
            return readLine();
        }

        int c = raw.read();
        if (c < 0) return null;

        if (c == 27) { // ESC
            // Check if there's more (escape sequence)
            if (raw.available() > 0) {
                StringBuilder seq = new StringBuilder("\033");
                int c2 = raw.read();
                seq.append((char)c2);
                if (c2 == '[' && raw.available() > 0) {
                    int c3 = raw.read();
                    seq.append((char)c3);
                    if (c3 == '5' || c3 == '6') {
                        // PgUp/PgDn: read the trailing '~'
                        if (raw.available() > 0) seq.append((char)raw.read());
                    }
                }
                return seq.toString();
            }
            return "\033";
        }

        if (c == 13 || c == 10) return "\n";
        return String.valueOf((char)c);
    }

    static String readLine() throws Exception {
        StringBuilder sb = new StringBuilder();
        int c;
        OUT.print(SHOW_CURSOR);
        flush();
        while ((c = System.in.read()) != -1) {
            if (c == '\n' || c == '\r') break;
            if (c == 127 || c == 8) {
                if (sb.length() > 0) sb.deleteCharAt(sb.length()-1);
            } else {
                sb.append((char)c);
            }
        }
        OUT.print(HIDE_CURSOR);
        return sb.toString();
    }
}
