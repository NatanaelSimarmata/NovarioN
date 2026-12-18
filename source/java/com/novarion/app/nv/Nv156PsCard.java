package com.novarion.app.nv;

/**
 * NovarioN 1.23 r5 (ps): one song card's own settings in the Poster (saved in the project JSON as Ps.pcards, keyed by song id).
 * dx/dy = offset from its group slot (fractions of poster W/H), ks = own scale, rot = extra rotation (deg) — used only in
 * "Atur sendiri-sendiri". body/rim = own card / border colour (0 = follow the group colour, which 0 = default look).
 * All fields optional with defaults, so old projects open unchanged.
 */
final class Nv156PsCard {
    String id = "";
    float dx, dy, ks = 1f, rot;
    int body, rim;

    Nv156PsCard() {}
    Nv156PsCard(String id) { this.id = id == null ? "" : id; }

    Nv156PsCard copy() {
        Nv156PsCard c = new Nv156PsCard(id);
        c.dx = dx; c.dy = dy; c.ks = ks; c.rot = rot; c.body = body; c.rim = rim;
        return c;
    }

    boolean moved() { return Math.abs(dx) > 1e-4f || Math.abs(dy) > 1e-4f || Math.abs(ks - 1f) > 1e-4f || Math.abs(rot) > 1e-3f; }
    void resetPose() { dx = 0; dy = 0; ks = 1f; rot = 0; }
}
