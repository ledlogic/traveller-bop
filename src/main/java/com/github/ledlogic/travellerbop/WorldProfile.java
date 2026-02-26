package com.github.ledlogic.travellerbop;

/**
 * Mongoose Traveller v2 Universal World Profile (UWP) parser and data holder.
 * Format: SAPPGLT-T  (Starport, Atmo, Pop, Gov, Law, Tech + Trade codes)
 * Example: B867974-B  (Diaspora sector border world)
 */
public class WorldProfile {
    public final String name;
    public final String uwp;
    public final String sectorHex;  // e.g. "1809"
    public final String tradeClassifications;

    // Parsed UWP digits
    public final int starport;   // A-E, X
    public final int size;
    public final int atmosphere;
    public final int population;
    public final int government;
    public final int lawLevel;
    public final int techLevel;

    // Derived
    public final String populationDesc;
    public final String atmosphereDesc;
    public final String governmentType;
    public final String starportName;

    public WorldProfile(String name, String uwp, String sectorHex, String tradeClassifications) {
        this.name = name;
        this.uwp = uwp.toUpperCase().trim();
        this.sectorHex = sectorHex;
        this.tradeClassifications = tradeClassifications;

        // Parse UWP: SAAHPGL-T
        char sp = this.uwp.charAt(0);
        this.starport = starportValue(sp);
        this.size = hexVal(this.uwp.charAt(1));
        this.atmosphere = hexVal(this.uwp.charAt(2));
        this.population = hexVal(this.uwp.charAt(4));
        this.government = hexVal(this.uwp.charAt(5));
        this.lawLevel = hexVal(this.uwp.charAt(6));
        // index 7 is '-'
        this.techLevel = (this.uwp.length() > 8) ? hexVal(this.uwp.charAt(8)) : 0;

        this.starportName = describeStarport(sp);
        this.atmosphereDesc = describeAtmosphere(atmosphere);
        this.governmentType = describeGovernment(government);
        this.populationDesc = describePopulation(population);
    }

    private int hexVal(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'A' && c <= 'Z') return c - 'A' + 10;
        return 0;
    }

    private int starportValue(char c) {
        switch (c) {
            case 'A': return 5; case 'B': return 4; case 'C': return 3;
            case 'D': return 2; case 'E': return 1; default: return 0;
        }
    }

    private String describeStarport(char c) {
        switch (c) {
            case 'A': return "Class A Starport (Excellent)";
            case 'B': return "Class B Starport (Good)";
            case 'C': return "Class C Starport (Routine)";
            case 'D': return "Class D Starport (Poor)";
            case 'E': return "Class E Starport (Frontier)";
            default:  return "No Starport";
        }
    }

    private String describeAtmosphere(int atmo) {
        switch (atmo) {
            case 0:  return "None";
            case 1:  return "Trace";
            case 2:  return "Very Thin, Tainted";
            case 3:  return "Very Thin";
            case 4:  return "Thin, Tainted";
            case 5:  return "Thin";
            case 6:  return "Standard";
            case 7:  return "Standard, Tainted";
            case 8:  return "Dense";
            case 9:  return "Dense, Tainted";
            case 10: return "Exotic";
            case 11: return "Corrosive";
            case 12: return "Insidious";
            default: return "Unknown";
        }
    }

    private String describeGovernment(int gov) {
        switch (gov) {
            case 0:  return "No Government";
            case 1:  return "Company/Corporation";
            case 2:  return "Participating Democracy";
            case 3:  return "Self-Perpetuating Oligarchy";
            case 4:  return "Representative Democracy";
            case 5:  return "Feudal Technocracy";
            case 6:  return "Captive Government";
            case 7:  return "Balkanization";
            case 8:  return "Civil Service Bureaucracy";
            case 9:  return "Impersonal Bureaucracy";
            case 10: return "Charismatic Dictator";
            case 11: return "Non-Charismatic Dictator";
            case 12: return "Charismatic Oligarchy";
            case 13: return "Religious Dictatorship";
            default: return "Unknown Government";
        }
    }

    private String describePopulation(int pop) {
        switch (pop) {
            case 0:  return "Uninhabited";
            case 1:  return "Tens";
            case 2:  return "Hundreds";
            case 3:  return "Thousands";
            case 4:  return "Tens of Thousands";
            case 5:  return "Hundreds of Thousands";
            case 6:  return "Millions";
            case 7:  return "Tens of Millions";
            case 8:  return "Hundreds of Millions";
            case 9:  return "Billions";
            case 10: return "Tens of Billions";
            default: return "Unknown";
        }
    }

    /** Generate the world from a UWP, with optional name and sector hex overrides. */
    public static WorldProfile createBorderWorld(String uwpOverride, String nameOverride, String hexOverride) {
        String uwp  = (uwpOverride  != null && !uwpOverride.isEmpty())  ? uwpOverride  : "B867974-B";
        String name = (nameOverride != null && !nameOverride.isEmpty())  ? nameOverride : deriveWorldName(uwp);
        String hex  = (hexOverride  != null && !hexOverride.isEmpty())   ? hexOverride  : "1809";
        return new WorldProfile(name, uwp, hex, deriveTradeClassifications(uwp));
    }

    /** Convenience overload with no hex override. */
    public static WorldProfile createBorderWorld(String uwpOverride, String nameOverride) {
        return createBorderWorld(uwpOverride, nameOverride, null);
    }

    /** Convenience overload with no name or hex override. */
    public static WorldProfile createBorderWorld(String uwpOverride) {
        return createBorderWorld(uwpOverride, null, null);
    }

    private static String deriveWorldName(String uwp) {
        // Generate a plausible Solomani/Imperial border world name
        String[] prefixes = {"Kar","Sol","Dia","Ter","Nova","Alta","Rim","San","Del","Cas"};
        String[] suffixes = {"pora","tani","nari","heim","berg","world","Prime","Minor","Major",""};
        int hash = Math.abs(uwp.hashCode());
        return prefixes[hash % prefixes.length] + suffixes[(hash / 10) % suffixes.length];
    }

    private static String deriveTradeClassifications(String uwp) {
        StringBuilder tc = new StringBuilder();
        int atmo = hexVal2(uwp.charAt(2));
        int hydro = hexVal2(uwp.charAt(3));
        int pop = hexVal2(uwp.charAt(4));
        int gov = hexVal2(uwp.charAt(5));
        int law = hexVal2(uwp.charAt(6));

        if (atmo >= 4 && atmo <= 9 && hydro >= 4 && hydro <= 8 && pop >= 5 && pop <= 7)
            tc.append("Ag ");
        if (atmo == 0 && hydro == 0) tc.append("Ba ");
        if (pop >= 9) tc.append("Hi ");
        if (pop <= 1) tc.append("Lo ");
        if (gov <= 1 && law <= 1) tc.append("Na ");
        if (atmo >= 4 && atmo <= 9 && hydro >= 4 && hydro <= 8 && pop >= 4 && pop <= 8)
            tc.append("Ri ");
        if (atmo >= 4 && hydro == 0) tc.append("De ");
        if (atmo > 1 && hydro > 0) tc.append("Ga ");  // simplified garden

        return tc.toString().trim();
    }

    private static int hexVal2(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'A' && c <= 'Z') return c - 'A' + 10;
        return 0;
    }

    @Override
    public String toString() {
        return String.format("%s  %s  %s", name, uwp, tradeClassifications);
    }
}
