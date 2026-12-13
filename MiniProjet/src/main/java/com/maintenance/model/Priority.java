package com.maintenance.model;

public enum Priority {
    CRITIQUE(8, 1),
    HAUTE(4, 3),
    NORMALE(2, 7),
    BASSE(1, 14);

    private int weight;
    private int maxDays;

    Priority(int weight, int maxDays) {
        this.weight = weight;
        this.maxDays = maxDays;
    }

    public int getWeight()  { return weight; }
    public int getMaxDays() { return maxDays; }


    public int score(int waitingDays) {
        if (waitingDays < 0) {
            throw new IllegalArgumentException("Waiting days cannot be negative: " + waitingDays);
        }
        return weight * (1 + waitingDays);
    }
}