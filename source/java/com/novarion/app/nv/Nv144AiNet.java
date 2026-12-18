package com.novarion.app.nv;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;


final class Nv144AiNet {
    private Nv144AiNet() {}

    static {
        try {
            Nv105T.p("ai144_offline",
                    "You're offline — AI needs internet; simple commands still work.",
                    "Kamu sedang offline — AI butuh internet; perintah sederhana tetap jalan.",
                    "Vous êtes hors ligne — l'IA a besoin d'Internet ; les commandes simples fonctionnent toujours.",
                    "Offline vagy — az AI-hoz internet kell; az egyszerű parancsok továbbra is működnek.",
                    "オフラインです — AI にはインターネットが必要です。簡単なコマンドは引き続き使えます。",
                    "你目前離線 — AI 需要網路;簡單指令仍可使用。");
            Nv105T.p("ai144_off_ai",
                    "No internet connection. AI answers need internet (not counted). Simple commands like \"volume 50\" or \"pause\" still work.",
                    "Tidak ada koneksi internet. Jawaban AI butuh internet (tidak dihitung). Perintah sederhana seperti \"volume 50\" atau \"pause\" tetap jalan.",
                    "Pas de connexion Internet. Les réponses de l'IA nécessitent Internet (non comptées). Les commandes simples comme « volume 50 » ou « pause » fonctionnent toujours.",
                    "Nincs internetkapcsolat. Az AI-válaszokhoz internet kell (nem számít bele). Az egyszerű parancsok, pl. „volume 50” vagy „pause”, működnek.",
                    "インターネットに接続されていません。AI の回答にはインターネットが必要です(回数には含まれません)。「volume 50」「pause」などの簡単なコマンドは使えます。",
                    "沒有網路連線。AI 回答需要網路(不計次數)。「volume 50」或「pause」等簡單指令仍可使用。");
            Nv105T.p("ai144_off_song",
                    "Searching for \"%1$s\" needs internet. Try again when you're online.",
                    "Mencari \"%1$s\" butuh internet. Coba lagi saat online.",
                    "La recherche de « %1$s » nécessite Internet. Réessayez une fois en ligne.",
                    "A(z) „%1$s” kereséséhez internet kell. Próbáld újra online.",
                    "「%1$s」の検索にはインターネットが必要です。オンライン時にもう一度お試しください。",
                    "搜尋「%1$s」需要網路,請在連線後再試。");
        } catch (Throwable ignored) {}
    }

    static void init() {}


    static boolean online(Context c) {
        try {
            if (c == null) c = NvCtx.ctx();
            if (c == null) return true;
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return true;
            Network n = cm.getActiveNetwork();
            if (n != null) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(n);
                if (nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return true;
            }
            Network[] all = cm.getAllNetworks();
            if (all != null) for (Network x : all) {
                if (x == null) continue;
                NetworkCapabilities nc = cm.getNetworkCapabilities(x);
                if (nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return true;
            }
            return false;
        } catch (Throwable t) { return true; }
    }
}
