package com.github.ledlogic.travellerbop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Generates nations, leaders, and political landscape from a Traveller UWP.
 * Uses the government code, population, and other factors to create
 * appropriate political factions for a Solomani/Imperial border world.
 */
public class WorldGenerator {

    private final Random rand;

    // Leader name components - mix of Solomani (Latin/European) and Imperial names
    private static final String[] SOL_FIRST = {
        "Marco", "Elena", "Carlos", "Sofia", "Rodrigo", "Marta", "Antonio",
        "Isabella", "Diego", "Carmen", "Rafael", "Lucia", "Fernando", "Rosa"
    };
    private static final String[] IMP_FIRST = {
        "Strephon", "Arden", "Norris", "Lucan", "Seldrian", "Dulinor",
        "Vland", "Gvoudzon", "Helia", "Krin", "Morn", "Trin"
    };
    private static final String[] SOL_LAST = {
        "Martez", "Vega", "Solis", "Ramos", "Torres", "Delgado",
        "Herrera", "Fuentes", "Castillo", "Mendoza", "Reyes", "Cruz"
    };
    private static final String[] IMP_LAST = {
        "Alkhalikoi", "Megushari", "Tukera", "Hortalez", "Ling", "Dashwood",
        "Scaramouche", "Trumer", "Olubusola", "Astridi", "Delgado-Shun"
    };

    private static final String[] NEUTRAL_LAST = {
        "Smith", "Chen", "Okafor", "Petrov", "Yamamoto", "al-Rashid", "Kowalski"
    };

    public WorldGenerator(long seed) {
        this.rand = new Random(seed);
    }

    /**
     * Generate a set of nations appropriate to the world's UWP.
     * The government code determines political structure.
     * Population determines how many significant factions exist.
     */
    public List<Nation> generateNations(WorldProfile world) {
        List<Nation> nations = new ArrayList<>();
        int gov = world.government;
        int pop = world.population;

        // Number of distinct political entities:
        // Balkanized (gov 7) = many, Oligarchy/Democracy = few
        int count;
        if (gov == 7) count = 5 + rand.nextInt(4);  // Balkanized
        else if (pop >= 8) count = 4 + rand.nextInt(3);  // High pop = more factions
        else if (pop <= 3) count = 2 + rand.nextInt(2);  // Low pop = fewer
        else count = 3 + rand.nextInt(3);

        count = Math.min(count, 8);  // cap at 8 for UI

        // Assign ideological distribution for border world
        // This is a contested world - roughly balanced but slight lean
        // depending on the world's history
        int imperialBias = rand.nextInt(40) - 20; // -20 to +20

        List<int[]> loyaltyBrackets = distributeLoyalties(count, imperialBias);

        for (int i = 0; i < count; i++) {
            int[] bracket = loyaltyBrackets.get(i);
            int loyalty = bracket[0] + rand.nextInt(bracket[1] + 1);
            nations.add(generateNation(i, loyalty, world, gov, pop));
        }

        return nations;
    }

    private List<int[]> distributeLoyalties(int count, int bias) {
        // Returns [baseValue, range] pairs for loyalty generation
        List<int[]> brackets = new ArrayList<>();
        // Always have at least one strongly Imperial and one strongly Solomani
        brackets.add(new int[]{50 + bias, 30});   // Imperial stronghold
        brackets.add(new int[]{-80 + bias, 30});  // Solomani stronghold
        for (int i = 2; i < count; i++) {
            int base = rand.nextInt(160) - 80 + bias;
            base = Math.max(-90, Math.min(90, base));
            brackets.add(new int[]{base, 20});
        }
        Collections.shuffle(brackets, rand);
        return brackets;
    }

    private Nation generateNation(int index, int loyalty, WorldProfile world, int gov, int pop) {
        boolean solomaniLeaning = loyalty < 0;
        boolean neutral = Math.abs(loyalty) < 25;

        // Name the nation based on ideology and world characteristics
        String name = generateNationName(index, solomaniLeaning, neutral, world);

        // Generate leader
        String[] leaderData = generateLeader(solomaniLeaning, neutral, gov);
        String leaderName = leaderData[0];
        String leaderTitle = leaderData[1];
        String ideology = leaderData[2];

        // Stats based on UWP and position
        int stability = 30 + rand.nextInt(50);
        if (world.techLevel >= 10) stability += 10;  // High tech = stable
        if (gov == 7) stability -= 15;  // Balkanized = less stable
        stability = Math.max(10, Math.min(90, stability));

        int military = 20 + rand.nextInt(60);
        if (world.lawLevel >= 8) military += 10;  // High law = militarized
        military = Math.max(10, Math.min(90, military));

        int economy = 20 + rand.nextInt(60);
        if (world.techLevel >= 9) economy += 15;
        if (world.tradeClassifications.contains("Ri")) economy += 10;
        economy = Math.max(10, Math.min(90, economy));

        // Population in millions
        int natPop = 1 + rand.nextInt(Math.max(1, (int)Math.pow(2, pop - 2)));

        return new Nation(name, leaderName, leaderTitle, ideology,
                         loyalty, stability, military, economy, natPop, index);
    }

    private String generateNationName(int index, boolean solomani, boolean neutral, WorldProfile world) {
        String[] solNames = {
            "Terran Commonwealth", "Solomani Union", "People's Republic",
            "Free States", "Democratic Federation", "Confederation of " + world.name,
            "Solomani Alliance", "Southern Coalition"
        };
        String[] impNames = {
            "Imperial Domain of " + world.name, "Archduchess's Province",
            "Noble Houses Alliance", "Imperial Protectorate", "Megacorporate Enclave",
            "Third Imperium Territory", "Imperial March", "Subsector Compact"
        };
        String[] neutNames = {
            world.name + " Republic", "Free City of Portam",
            "Merchant's Collective", world.name + " Neutral Zone",
            "Independent States", "Commercial League"
        };

        if (neutral) return neutNames[index % neutNames.length];
        if (solomani) return solNames[index % solNames.length];
        return impNames[index % impNames.length];
    }

    private String[] generateLeader(boolean solomani, boolean neutral, int gov) {
        String firstName, lastName, title, ideology;

        if (neutral) {
            firstName = rand.nextBoolean() ? SOL_FIRST[rand.nextInt(SOL_FIRST.length)]
                                          : IMP_FIRST[rand.nextInt(IMP_FIRST.length)];
            lastName = NEUTRAL_LAST[rand.nextInt(NEUTRAL_LAST.length)];
            ideology = "Neutral / Pragmatist";
        } else if (solomani) {
            firstName = SOL_FIRST[rand.nextInt(SOL_FIRST.length)];
            lastName = SOL_LAST[rand.nextInt(SOL_LAST.length)];
            ideology = "Solomani Cause";
        } else {
            firstName = IMP_FIRST[rand.nextInt(IMP_FIRST.length)];
            lastName = IMP_LAST[rand.nextInt(IMP_LAST.length)];
            ideology = "Imperial Loyalist";
        }

        // Title based on government type
        switch (gov) {
            case 0: case 1: title = "Director"; break;
            case 2: case 4: title = "President"; break;
            case 3: case 9: title = "Chancellor"; break;
            case 5:  title = "Technocrat-General"; break;
            case 6:  title = "Governor"; break;
            case 7:  title = solomani ? "Comandante" : "Warlord"; break;
            case 8:  title = "Minister"; break;
            case 10: title = solomani ? "El Presidente" : "Archduke"; break;
            case 11: title = "Marshal"; break;
            case 12: title = "Grand Oligarch"; break;
            case 13: title = "High Priest"; break;
            default: title = "Leader"; break;
        }

        return new String[]{firstName + " " + lastName, title, ideology};
    }

    /** Generate a seed world name using the hex position */
    public static String generateWorldName(String hex) {
        // Deterministic name from hex
        String[] parts1 = {"Kar","Sol","Nova","Alta","Rim","San","Del","Kas","Vla","Ter","Ber","For"};
        String[] parts2 = {"pora","tani","heim","nari","world","berg","Prime","Minor","nex","dis"};
        int h = Math.abs(hex.hashCode());
        return parts1[h % parts1.length] + parts2[(h / parts1.length) % parts2.length];
    }
}
