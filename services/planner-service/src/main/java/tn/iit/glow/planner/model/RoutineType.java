package tn.iit.glow.planner.model;

public enum RoutineType {
    SKINCARE, MAKEUP;

    public ProductCategory productCategory() {
        return this == SKINCARE ? ProductCategory.SKINCARE : ProductCategory.MAKEUP;
    }
}
