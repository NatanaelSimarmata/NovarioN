package com.novarion.app.nv;


public final class Nv156FxSet {
    public final boolean[] on = new boolean[Nv156FxPure.N];
    public final float[] amt = Nv156FxPure.DEF.clone();

    public Nv156FxSet() {}

    public Nv156FxSet copy() {
        Nv156FxSet c = new Nv156FxSet();
        System.arraycopy(on, 0, c.on, 0, Nv156FxPure.N);
        System.arraycopy(amt, 0, c.amt, 0, Nv156FxPure.N);
        return c;
    }

    public boolean any() { return Nv156FxPure.any(on); }


    public void sanitize() { for (int i = 0; i < Nv156FxPure.N; i++) amt[i] = Nv156FxPure.clampAmt(amt[i]); }

    public long sig() { return Nv156FxPure.sig(on, amt); }
}
