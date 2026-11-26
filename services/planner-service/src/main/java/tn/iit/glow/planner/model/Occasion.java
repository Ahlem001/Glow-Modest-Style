package tn.iit.glow.planner.model;

/**
 * Occasions acceptees par l'API du Planner.
 * recommendationValue = valeur attendue par le Recommendation Service (gRPC, champ Criteria.occasion).
 */
public enum Occasion {
    DAILY("quotidien", "quotidien"),
    WORK("travail", "travail"),
    UNIVERSITY("quotidien", "universite"),
    WEDDING("mariage", "mariage"),
    EID("soiree", "Aid"),
    PARTY("soiree", "soiree"),
    CASUAL("quotidien", "decontracte"),
    TRAVEL("quotidien", "voyage");

    private final String recommendationValue;
    private final String label;

    Occasion(String recommendationValue, String label) {
        this.recommendationValue = recommendationValue;
        this.label = label;
    }

    public String recommendationValue() {
        return recommendationValue;
    }

    public String label() {
        return label;
    }
}
