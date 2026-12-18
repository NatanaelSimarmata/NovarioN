package com.novarion.app.nv;


public final class Nv165BadgePure {
    private Nv165BadgePure() {}


    public static float centredRightX(float cx, float badgeW) { return cx + badgeW / 2f; }


    public static float landBadgeCyOffset() { return 13f; }


    public static float spaceBetweenCentreOffset(float elapsedW, float remainingW) {
        return (elapsedW - remainingW) / 2f;
    }


    public static boolean fits(float barW, float badgeW, float elapsedW, float remainingW, float gap) {
        return badgeW > 0f && elapsedW + gap + badgeW + gap + remainingW <= barW;
    }
}
