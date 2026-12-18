package com.novarion.app.nv;

/**
 * NovarioN 1.23 r14 (worker E) — quality-badge position geometry (Nova 2026-12-13 17:44,
 * tasks/r14-badge-position.jpg): badge centred between the elapsed (left) and remaining (right)
 * time labels under the progress bar, Audio/Video + landscape; Vinyl portrait unchanged.
 * Pure so qa165/badge can test it without Android.
 */
public final class Nv165BadgePure {
    private Nv165BadgePure() {}

    /** Right edge x for drawBadge (right-aligned) so the pill is centred at cx. */
    public static float centredRightX(float cx, float badgeW) { return cx + badgeW / 2f; }

    /**
     * Landscape overlay (Nv145PlView.drawLand): badge centre y for a progress bar at by (dp units
     * relative to by). Time labels are 10dp text with baseline by+16, so their visual centre is
     * ~by+12.5; by+13 aligns the 26dp pill with them, pill top at by (bar bottom edge by+2 is
     * covered only behind the pill) and pill bottom at by+26 — exactly the panel bottom in the
     * clamped case (by = panelBottom-26), inside it otherwise.
     */
    public static float landBadgeCyOffset() { return 13f; }

    /**
     * Audio/Video Compose times Row is SpaceBetween with three children (elapsed, badge, remaining):
     * equal gaps, so the badge centre sits this far right of the Row centre. A few dp for normal
     * "0:16"/"-3:15" labels; the badge is centred between the labels by construction.
     */
    public static float spaceBetweenCentreOffset(float elapsedW, float remainingW) {
        return (elapsedW - remainingW) / 2f;
    }

    /** True if the pill fits between the two time labels with at least gap on each side. */
    public static boolean fits(float barW, float badgeW, float elapsedW, float remainingW, float gap) {
        return badgeW > 0f && elapsedW + gap + badgeW + gap + remainingW <= barW;
    }
}
