package com.novarion.app.nv;


public final class Nv308Pure {
    private Nv308Pure() {}


    public static boolean isLocalId(String id) {
        return id != null && (id.startsWith("LOCAL_") || id.startsWith("nvl:"));
    }


    public static boolean ensureOnPlay(String id) { return isLocalId(id); }


    public static boolean needInsert(boolean rowExists) { return !rowExists; }


    public static boolean canDelegate(String tappedId, String currentId, String flowSongId) {
        return tappedId != null && tappedId.equals(currentId) && tappedId.equals(flowSongId);
    }
}
