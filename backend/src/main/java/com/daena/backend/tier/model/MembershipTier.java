package com.daena.backend.tier.model;

public enum MembershipTier {
    REGULAR("Regular", 1),
    LOYAL("Loyal", 2),
    PREMIUM("Elite", 3),  // Displayed as "Elite" in UI
    VIP("Gold", 4);       // Displayed as "Gold" in UI
    
    private final String displayName;
    private final int hierarchyLevel;
    
    MembershipTier(String displayName, int hierarchyLevel) {
        this.displayName = displayName;
        this.hierarchyLevel = hierarchyLevel;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public int getHierarchyLevel() {
        return hierarchyLevel;
    }
    
    public static MembershipTier fromString(String tier) {
        if (tier == null) return REGULAR;
        try {
            return MembershipTier.valueOf(tier.toUpperCase());
        } catch (IllegalArgumentException e) {
            return REGULAR;
        }
    }
    
    public boolean isHigherThan(MembershipTier other) {
        return this.hierarchyLevel > other.hierarchyLevel;
    }
    
    public boolean isHigherOrEqualTo(MembershipTier other) {
        return this.hierarchyLevel >= other.hierarchyLevel;
    }
}
