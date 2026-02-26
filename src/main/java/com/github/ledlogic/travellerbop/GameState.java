package com.github.ledlogic.travellerbop;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Central game state for Balance of Power: Solomani Rim.
 * Manages resources, turn progression, and victory conditions.
 */
public class GameState {
    public enum GamePhase { SETUP, ALLOCATION, RESOLUTION, GAME_OVER }
    public enum Faction { IMPERIAL, SOLOMANI }

    public WorldProfile world;
    public List<Nation> nations;
    public Faction playerFaction;  // which side the human controls

    // Resources - tracked by faction name for clarity
    public int imperialCredits = 500;
    public int imperialTroops  = 30;
    public int solomaniCredits = 500;
    public int solomaniTroops  = 30;

    // Pending allocations for this turn (always from the player's perspective)
    public int[] pendingPlayerCredits;
    public int[] pendingPlayerTroops;

    public int turn = 1;
    public int maxTurns = 20;
    public GamePhase phase = GamePhase.SETUP;
    public List<String> messageLog = new ArrayList<>();
    public Random rand;

    public int globalTension = 0;  // 0-100

    public GameState(WorldProfile world, List<Nation> nations, Faction playerFaction, long seed) {
        this.world = world;
        this.nations = nations;
        this.playerFaction = playerFaction;
        this.rand = new Random(seed);
        this.pendingPlayerCredits = new int[nations.size()];
        this.pendingPlayerTroops  = new int[nations.size()];
        this.phase = GamePhase.ALLOCATION;

        if (playerFaction == Faction.IMPERIAL) {
            addLog("=== IMPERIAL COMMAND BRIEFING ===");
            addLog("World: " + world.name + " (" + world.uwp + ")");
            addLog("Location: " + world.sectorHex + " - Solomani Border Region");
            addLog("Your Mission: Secure " + world.name + " for the Third Imperium.");
            addLog("You control Imperial credits and troop deployments.");
            addLog("The Solomani Confederation opposes you at every turn.");
        } else {
            addLog("=== SOLOMANI CONFEDERATION BRIEFING ===");
            addLog("World: " + world.name + " (" + world.uwp + ")");
            addLog("Location: " + world.sectorHex + " - Solomani Border Region");
            addLog("Your Mission: Liberate " + world.name + " for the Solomani Cause.");
            addLog("You control Confederation credits and troop deployments.");
            addLog("The Third Imperium's agents oppose you at every turn.");
        }
    }

    public void addLog(String msg) {
        messageLog.add(msg);
        if (messageLog.size() > 200) messageLog.remove(0);
    }

    // --- Convenience: player's current resources ---
    public int getPlayerCredits() {
        return playerFaction == Faction.IMPERIAL ? imperialCredits : solomaniCredits;
    }
    public int getPlayerTroops() {
        return playerFaction == Faction.IMPERIAL ? imperialTroops : solomaniTroops;
    }
    public String getPlayerTag()   { return playerFaction == Faction.IMPERIAL ? "[IMP]" : "[SOL]"; }
    public String getAITag()       { return playerFaction == Faction.IMPERIAL ? "[SOL]" : "[IMP]"; }
    public String getPlayerName()  { return playerFaction == Faction.IMPERIAL ? "Imperial" : "Solomani"; }
    public String getAIName()      { return playerFaction == Faction.IMPERIAL ? "Solomani" : "Imperial"; }

    /** Commit resources to a nation */
    public boolean allocateCredits(int nationIndex, int amount) {
        if (nationIndex < 0 || nationIndex >= nations.size()) return false;
        int totalPending = Arrays.stream(pendingPlayerCredits).sum();
        if (totalPending + amount > getPlayerCredits()) return false;
        pendingPlayerCredits[nationIndex] += amount;
        return true;
    }

    public boolean deallocateCredits(int nationIndex, int amount) {
        if (nationIndex < 0 || nationIndex >= nations.size()) return false;
        amount = Math.min(amount, pendingPlayerCredits[nationIndex]);
        pendingPlayerCredits[nationIndex] -= amount;
        return true;
    }

    public boolean allocateTroops(int nationIndex, int amount) {
        if (nationIndex < 0 || nationIndex >= nations.size()) return false;
        int totalPending = Arrays.stream(pendingPlayerTroops).sum();
        if (totalPending + amount > getPlayerTroops()) return false;
        pendingPlayerTroops[nationIndex] += amount;
        return true;
    }

    public boolean deallocateTroops(int nationIndex, int amount) {
        if (nationIndex < 0 || nationIndex >= nations.size()) return false;
        amount = Math.min(amount, pendingPlayerTroops[nationIndex]);
        pendingPlayerTroops[nationIndex] -= amount;
        return true;
    }

    public int getPendingCreditsTotal() { return Arrays.stream(pendingPlayerCredits).sum(); }
    public int getPendingTroopsTotal()  { return Arrays.stream(pendingPlayerTroops).sum(); }

    /** AI makes allocations for the opposing faction */
    private void aiAllocate() {
        int[] aiCredits = new int[nations.size()];
        int[] aiTroops  = new int[nations.size()];

        // AI resources depend on which side AI controls
        int creditsLeft = (playerFaction == Faction.IMPERIAL) ? solomaniCredits : imperialCredits;
        int troopsLeft  = (playerFaction == Faction.IMPERIAL) ? solomaniTroops  : imperialTroops;

        List<Integer> priorities = new ArrayList<>();
        for (int i = 0; i < nations.size(); i++) priorities.add(i);

        // AI prioritizes nations that are drifting toward the player and contested ones
        final boolean aiIsSolomani = (playerFaction == Faction.IMPERIAL);
        priorities.sort((a, b) -> {
            Nation na = nations.get(a), nb = nations.get(b);
            // Solomani AI targets high-Imperial-loyalty nations; Imperial AI targets high-Solomani ones
            int scoreA = aiIsSolomani ? -na.getLoyalty() : na.getLoyalty();
            int scoreB = aiIsSolomani ? -nb.getLoyalty() : nb.getLoyalty();
            scoreA += pendingPlayerTroops[a] * 2;
            scoreB += pendingPlayerTroops[b] * 2;
            return Integer.compare(scoreB, scoreA);
        });

        for (int idx : priorities) {
            Nation n = nations.get(idx);
            if (creditsLeft <= 0 && troopsLeft <= 0) break;

            int creditAlloc = Math.min(creditsLeft, 20 + rand.nextInt(30));
            int troopAlloc  = Math.min(troopsLeft, rand.nextInt(8));

            if (pendingPlayerTroops[idx] > 0)
                troopAlloc = Math.min(troopsLeft, pendingPlayerTroops[idx] + rand.nextInt(5));

            // Don't waste on already-locked nations
            boolean alreadyLocked = aiIsSolomani ? n.getLoyalty() < -70 : n.getLoyalty() > 70;
            if (alreadyLocked) { creditAlloc = Math.min(10, creditAlloc); troopAlloc = 0; }

            aiCredits[idx] = creditAlloc;
            aiTroops[idx]  = troopAlloc;
            creditsLeft -= creditAlloc;
            troopsLeft  -= troopAlloc;
        }

        String aiTag = getAITag();
        for (int i = 0; i < nations.size(); i++) {
            if (playerFaction == Faction.IMPERIAL)
                nations.get(i).commitSolomaniResources(aiTroops[i], aiCredits[i]);
            else
                nations.get(i).commitImperialResources(aiTroops[i], aiCredits[i]);
            if (aiCredits[i] > 0 || aiTroops[i] > 0)
                addLog(String.format("%s Deploys %dMCr, %d troops to %s",
                       aiTag, aiCredits[i], aiTroops[i], nations.get(i).name));
        }
    }

    /** End turn: commit player allocations, run AI, resolve nations */
    public void endTurn() {
        if (phase != GamePhase.ALLOCATION) return;
        phase = GamePhase.RESOLUTION;

        addLog("--- TURN " + turn + " RESOLUTION ---");

        // Apply player allocations to the correct faction
        String playerTag = getPlayerTag();
        for (int i = 0; i < nations.size(); i++) {
            if (pendingPlayerCredits[i] > 0 || pendingPlayerTroops[i] > 0) {
                if (playerFaction == Faction.IMPERIAL)
                    nations.get(i).commitImperialResources(pendingPlayerTroops[i], pendingPlayerCredits[i]);
                else
                    nations.get(i).commitSolomaniResources(pendingPlayerTroops[i], pendingPlayerCredits[i]);
                addLog(String.format("%s Deploys %dMCr, %d troops to %s",
                       playerTag, pendingPlayerCredits[i], pendingPlayerTroops[i], nations.get(i).name));
            }
        }

        // AI allocates for the opposing faction
        aiAllocate();

        // Resolve each nation
        for (Nation n : nations) {
            n.resolveTurn(rand);
            for (String ev : n.getEvents())
                addLog("[" + n.name.substring(0, Math.min(12, n.name.length())) + "] " + ev);
        }

        // Replenish resources
        int imperialScore = getImperialScore();
        int totalScore    = getTotalPopulation();
        double imperialShare = (double) imperialScore / Math.max(1, totalScore);

        imperialCredits = 200 + (int)(imperialShare * 300);
        solomaniCredits = 200 + (int)((1 - imperialShare) * 300);
        imperialTroops  = 20  + (int)(imperialShare * 20);
        solomaniTroops  = 20  + (int)((1 - imperialShare) * 20);

        // Update tension
        int totalTroops = Arrays.stream(pendingPlayerTroops).sum();
        if (totalTroops > 20) globalTension = Math.min(100, globalTension + 5);
        else globalTension = Math.max(0, globalTension - 2);

        // Check victory
        turn++;
        if (turn > maxTurns || imperialShare >= 0.80 || imperialShare <= 0.20) {
            phase = GamePhase.GAME_OVER;
            addLog("=== GAME OVER ===");
            if (imperialShare >= 0.80)
                addLog("IMPERIAL VICTORY! " + world.name + " secured for the Third Imperium.");
            else if (imperialShare <= 0.20)
                addLog("SOLOMANI VICTORY! " + world.name + " falls to the Confederation.");
            else {
                String winner = imperialShare >= 0.5 ? "IMPERIAL" : "SOLOMANI";
                addLog(winner + " victory on points after " + maxTurns + " turns.");
            }
            // Did the player win?
            boolean imperialWin = imperialShare >= 0.80 || (turn > maxTurns && imperialShare > 0.5);
            boolean solomaniWin = imperialShare <= 0.20 || (turn > maxTurns && imperialShare <= 0.5);
            boolean playerWon = (playerFaction == Faction.IMPERIAL && imperialWin)
                             || (playerFaction == Faction.SOLOMANI && solomaniWin);
            addLog(playerWon ? ">>> CONGRATULATIONS, COMMANDER! <<<" : ">>> DEFEAT. The enemy has prevailed. <<<");
        } else {
            phase = GamePhase.ALLOCATION;
        }

        // Reset pending
        pendingPlayerCredits = new int[nations.size()];
        pendingPlayerTroops  = new int[nations.size()];

        addLog(String.format("New resources: %dMCr, %d troops (%s)",
               getPlayerCredits(), getPlayerTroops(), getPlayerName()));
    }

    public int getImperialScore()  { return nations.stream().mapToInt(Nation::getImperialScore).sum(); }
    public int getSolomaniScore()  { return nations.stream().mapToInt(Nation::getSolomaniScore).sum(); }
    public int getTotalPopulation(){ return nations.stream().mapToInt(Nation::getPopulation).sum(); }

    public double getImperialControlPercent() {
        return (double) getImperialScore() / Math.max(1, getTotalPopulation()) * 100.0;
    }

    /** Control % from the player's perspective */
    public double getPlayerControlPercent() {
        return playerFaction == Faction.IMPERIAL
            ? getImperialControlPercent()
            : 100.0 - getImperialControlPercent();
    }
}
