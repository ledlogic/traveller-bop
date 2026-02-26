package com.github.ledlogic.travellerbop;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Represents a nation/political entity on the border world.
 * Nations have loyalty to either the Third Imperium or Solomani Confederation,
 * plus internal stability, military strength, and economic health.
 */
public class Nation {
    public final String name;
    public final String leaderName;
    public final String leaderTitle;
    public final String ideology;
    public final int regionCode; // for hex map placement

    // Allegiance: -100 = fully Solomani, +100 = fully Imperial
    private int imperialLoyalty;
    private int stability;      // 0-100, how stable internally
    private int militaryStrength;   // 0-100
    private int economy;            // 0-100
    private int population;         // in millions

    private int imperialTroops = 0;
    private int solomaniTroops = 0;
    private int imperialCredits = 0;
    private int solomaniCredits = 0;

    private final List<String> events = new ArrayList<>();

    public Nation(String name, String leaderName, String leaderTitle,
                  String ideology, int initialLoyalty, int stability,
                  int military, int economy, int population, int regionCode) {
        this.name = name;
        this.leaderName = leaderName;
        this.leaderTitle = leaderTitle;
        this.ideology = ideology;
        this.imperialLoyalty = Math.max(-100, Math.min(100, initialLoyalty));
        this.stability = Math.max(0, Math.min(100, stability));
        this.militaryStrength = Math.max(0, Math.min(100, military));
        this.economy = Math.max(0, Math.min(100, economy));
        this.population = population;
        this.regionCode = regionCode;
    }

    public int getLoyalty() { return imperialLoyalty; }
    public int getStability() { return stability; }
    public int getMilitary() { return militaryStrength; }
    public int getEconomy() { return economy; }
    public int getPopulation() { return population; }
    public List<String> getEvents() { return events; }

    public String getAllegianceLabel() {
        if (imperialLoyalty >= 60)  return "Imperial";
        if (imperialLoyalty >= 20)  return "Pro-Imperial";
        if (imperialLoyalty >= -20) return "Neutral";
        if (imperialLoyalty >= -60) return "Pro-Solomani";
        return "Solomani";
    }

    public char getAllegianceChar() {
        if (imperialLoyalty >= 60)  return 'I';
        if (imperialLoyalty >= 20)  return 'i';
        if (imperialLoyalty >= -20) return '?';
        if (imperialLoyalty >= -60) return 's';
        return 'S';
    }

    public void commitImperialResources(int troops, int credits) {
        this.imperialTroops += troops;
        this.imperialCredits += credits;
    }

    public void commitSolomaniResources(int troops, int credits) {
        this.solomaniTroops += troops;
        this.solomaniCredits += credits;
    }


    /**
     * Process end-of-turn resolution based on committed resources.
     * Uses a modifier system similar to Balance of Power.
     */
    public void resolveTurn(Random rand) {
        events.clear();

        // Credit influence (economic leverage)
        int creditDelta = imperialCredits - solomaniCredits;
        int loyaltyChange = 0;

        if (creditDelta != 0) {
            // Diminishing returns past 50 credits
            loyaltyChange += (int)(Math.signum(creditDelta) * Math.min(15, Math.abs(creditDelta) / 5.0));
            if (imperialCredits > 0)
                events.add(String.format("Imperial economic aid: +%dMCr", imperialCredits));
            if (solomaniCredits > 0)
                events.add(String.format("Solomani economic aid: +%dMCr", solomaniCredits));
        }

        // Troop presence (military leverage)
        int troopDelta = imperialTroops - solomaniTroops;
        if (troopDelta != 0) {
            int troopInfluence = (int)(Math.signum(troopDelta) * Math.min(20, Math.abs(troopDelta) / 3.0));
            loyaltyChange += troopInfluence;

            // High troop presence risks destabilization
            int totalTroops = imperialTroops + solomaniTroops;
            if (totalTroops > 30) {
                int destab = rand.nextInt(totalTroops / 10);
                stability = Math.max(0, stability - destab);
                if (destab > 0)
                    events.add(String.format("Foreign troop presence destabilizes region (-%d stability)", destab));
            }

            if (imperialTroops > 0)
                events.add(String.format("Imperial troops present: %d battalions", imperialTroops));
            if (solomaniTroops > 0)
                events.add(String.format("Solomani troops present: %d battalions", solomaniTroops));
        }

        // Apply ideology modifier
        if (ideology.contains("Solomani")) loyaltyChange -= 3;
        if (ideology.contains("Imperial")) loyaltyChange += 3;

        // Stability affects how much loyalty can shift
        double stabilityFactor = stability / 100.0;
        loyaltyChange = (int)(loyaltyChange * (0.4 + stabilityFactor * 0.6));

        // Random event
        int rng = rand.nextInt(20);
        if (rng == 0) {
            events.add("Political scandal rocks " + leaderName + "'s government!");
            stability = Math.max(0, stability - rand.nextInt(15));
            loyaltyChange += (rand.nextBoolean() ? 1 : -1) * rand.nextInt(8);
        } else if (rng == 1 && economy > 50) {
            events.add("Economic prosperity increases government popularity.");
            stability = Math.min(100, stability + rand.nextInt(10));
        } else if (rng == 2) {
            String dir = rand.nextBoolean() ? "Imperial" : "Solomani";
            events.add("Popular sentiment shifts toward " + dir + " faction.");
            loyaltyChange += dir.equals("Imperial") ? rand.nextInt(5) : -rand.nextInt(5);
        } else if (rng == 3 && stability < 40) {
            events.add("Civil unrest! Protests against " + leaderName + ".");
            stability = Math.max(0, stability - rand.nextInt(8));
        } else if (rng == 4) {
            events.add("Assassination attempt on " + leaderTitle + " " + leaderName + " foiled.");
            stability = Math.max(0, stability - rand.nextInt(5));
        }

        imperialLoyalty = Math.max(-100, Math.min(100, imperialLoyalty + loyaltyChange));
        if (loyaltyChange != 0) {
            String dir = loyaltyChange > 0 ? "Imperial" : "Solomani";
            events.add(String.format("Loyalty shifts %+d toward %s (now %d)", loyaltyChange, dir, imperialLoyalty));
        }

        // Economy drift based on aid
        if (imperialCredits + solomaniCredits > 10)
            economy = Math.min(100, economy + rand.nextInt(5));
        else
            economy = Math.max(0, economy - rand.nextInt(3));

        // Reset turn allocations
        imperialTroops = 0;
        solomaniTroops = 0;
        imperialCredits = 0;
        solomaniCredits = 0;
    }

    /** Score for scoring: how many people are under Imperial vs Solomani control */
    public int getImperialScore() {
        return (int)(population * (imperialLoyalty + 100) / 200.0);
    }

    public int getSolomaniScore() {
        return population - getImperialScore();
    }
}
