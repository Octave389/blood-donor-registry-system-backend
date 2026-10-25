package kigali.blood.registry.models;

public enum DonationStatus {
    PLEDGED,
    SCREENED,
    COLLECTED,
    DEFERRED;

    // D2: PLEDGED -> SCREENED or DEFERRED, SCREENED -> COLLECTED or DEFERRED; COLLECTED and DEFERRED are terminal
    public boolean canMoveTo(DonationStatus target) {
        return switch (this) {
            case PLEDGED -> target == SCREENED || target == DEFERRED;
            case SCREENED -> target == COLLECTED || target == DEFERRED;
            case COLLECTED, DEFERRED -> false;
        };
    }
}
