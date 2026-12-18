# NovarioN 1.23 (vc23) worker "tx" — item C8: full translation audit (Nova 2026-12-12).
# exec'd from patch137.py (globals of patch105.py: W, B, smali, rd, wr, rep, method_span, LOG).
#  152-tx-1  work/res: Indonesian "streak" -> "runtutan" everywhere a streak is meant ("Bagikan streak" -> "Bagikan runtutan"),
#            Japanese "ストリーク" -> "連続記録" (same word as the flame tiles / 連続記録と実績). Only replaces values, never deletes keys.
#  152-tx-2  original-app Compose literals that bypassed every translation table -> Nv152Tx.ui(String) right after the
#            const-string (invoke-static/range so any register number works): "Listening Together", "Hosting Listen
#            Together" (player thumbnail), "No recognition history", CSV import "Preview", "Failed" toast fallbacks.
import re as _re152tx

def _set152tx(path, name, val):
    s = rd(path)
    v = val.replace('&', '&amp;').replace('<', '&lt;').replace("'", "\\'")
    pat = r'(<string name="' + _re152tx.escape(name) + r'">)[^<]*(</string>)'
    n = len(_re152tx.findall(pat, s))
    assert n == 1, '152-tx-1 %s: %s found %d' % (os.path.relpath(path, W), name, n)
    s = _re152tx.sub(pat, lambda m: m.group(1) + v + m.group(2), s)
    wr(path, s)

_res152tx = os.path.join(W, 'res')
_T152tx = {
    'values-in': [
        ('novarion_streak_share', 'Bagikan runtutan'),
        ('novarion434_widget_show_streak', 'Tampilkan runtutan'),
        ('novarion_streak_home_setting', 'Runtutan di Beranda'),
        ('novarion_streak_poster_label', 'RUNTUTAN MENDENGARKAN'),
        ('novarion_streak_recovery_blocked', 'Jatah pemulihan api ini habis, jadi runtutan lama berakhir'),
        ('novarion_streak_status_none', 'Putar satu lagu hari ini untuk memulai runtutan'),
    ],
    'values-ja': [
        ('novarion_streak_share', '連続記録を共有'),
        ('novarion434_widget_show_streak', '連続記録を表示'),
        ('novarion_streak_home_setting', 'ホームに連続記録を表示'),
        ('novarion_streak_poster_label', '連続再生記録'),
        ('novarion_streak_status_none', '今日1曲再生して連続記録を始めましょう'),
    ],
}
for _d152tx, _l152tx in _T152tx.items():
    _f152tx = os.path.join(_res152tx, _d152tx, 'strings.xml')
    for _n152tx, _v152tx in _l152tx:
        _set152tx(_f152tx, _n152tx, _v152tx)
LOG.append('OK 152-tx-1 res: runtutan (in) / 連続記録 (ja) wording, %d values' % sum(len(x) for x in _T152tx.values()))

# ---- 152-tx-2
def _ui152tx(cls, reg, lit, after):
    old = '    const-string %s, "%s"\n%s' % (reg, lit, after)
    new = ('    const-string %s, "%s"\n\n'
           '    invoke-static/range {%s .. %s}, Lcom/novarion/app/nv/Nv152Tx;->ui(Ljava/lang/String;)Ljava/lang/String;  # 1.23 C8\n\n'
           '    move-result-object %s\n%s') % (reg, lit, reg, reg, reg, after)
    rep(smali(cls), old, new, tag='152-tx-2 ui("%s") %s' % (lit, cls.split('/')[-1]))

_ui152tx('com/metrolist/music/ui/player/ThumbnailKt', 'v2', 'Listening Together', '\n    .line 229\n    .line 230\n    goto :goto_c\n')
_ui152tx('com/metrolist/music/ui/player/ThumbnailKt', 'v2', 'Hosting Listen Together', '\n    .line 241\n    .line 242\n    :goto_c\n')
_ui152tx('com/metrolist/music/ui/screens/recognition/RecognitionHistoryScreenKt$$ExternalSyntheticLambda1', 'v11', 'No recognition history', '')
_ui152tx('com/metrolist/music/ui/menu/CsvColumnMappingDialogKt$$ExternalSyntheticLambda1', 'v9', 'Preview', '')
for _c152tx in ('com/metrolist/music/ui/component/SupportDialogKt$SupportDialog$1$2$1$2$1$1$1',
                'com/metrolist/music/ui/component/SupportDialogKt$SupportDialog$1$2$1$2$2$1$1',
                'com/metrolist/music/ui/menu/PlayerMenuKt$PlayerMenu$14$1$1$4$1$1'):
    _ui152tx(_c152tx, 'p0', 'Failed', '')
LOG.append('OK 152-tx done')
