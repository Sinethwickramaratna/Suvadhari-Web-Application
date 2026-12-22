package com.suvadhari.familyapi.derivation;

/**
 * The kind of relationship a relative has to the person the tree is centred on. Blood kinds are
 * classified by generations up to the closest common ancestor (u) and down from it (d).
 */
public enum Kinship {
    PARENT(true),          // u=1, d=0
    CHILD(true),           // u=0, d=1
    SIBLING(true),         // u=1, d=1
    GRANDPARENT(true),     // u>=2, d=0 (grandparent, great-grandparent, ...)
    GRANDCHILD(true),      // u=0, d>=2
    AUNT_UNCLE(true),      // u>=2, d=1 (also great-aunt/uncle); lineage MARRIAGE for an aunt/uncle's spouse
    NIECE_NEPHEW(true),    // u=1, d>=2
    COUSIN(true),          // u>=2, d>=2 (first cousin, second cousin, once removed, ...)
    SPOUSE(false),
    PARENT_IN_LAW(false),
    CHILD_IN_LAW(false),
    SIBLING_IN_LAW(false),
    /** Any other tie through a marriage, e.g. "Father's wife", "Wife's son", "Cousin's husband". */
    RELATIVE_BY_MARRIAGE(false),
    LEGAL_GUARDIAN(false),
    WARD(false);

    private final boolean consanguineous;

    Kinship(boolean consanguineous) {
        this.consanguineous = consanguineous;
    }

    /** A line of descent (ancestry or shared ancestry), as opposed to a marriage or legal tie. */
    public boolean isDescentLine() {
        return consanguineous;
    }

    static Kinship classify(int up, int down) {
        if (down == 0) {
            return up == 1 ? PARENT : GRANDPARENT;
        }
        if (up == 0) {
            return down == 1 ? CHILD : GRANDCHILD;
        }
        if (up == 1) {
            return down == 1 ? SIBLING : NIECE_NEPHEW;
        }
        return down == 1 ? AUNT_UNCLE : COUSIN;
    }
}
