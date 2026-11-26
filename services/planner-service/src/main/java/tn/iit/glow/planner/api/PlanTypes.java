package tn.iit.glow.planner.api;

public final class PlanTypes {
    private PlanTypes() {}

    public enum Occasion {
        DAILY, WORK, UNIVERSITY, WEDDING, EID, PARTY, CASUAL, TRAVEL
    }

    public enum ProductCategory {
        HIJAB, CLOTHING, MAKEUP, SKINCARE
    }

    public enum RoutineType {
        SKINCARE, MAKEUP
    }

    public enum AvailabilityStatus {
        AVAILABLE, OUT_OF_STOCK, UNKNOWN
    }

    public enum PlanStatus {
        COMPLETE, PARTIAL
    }
}
