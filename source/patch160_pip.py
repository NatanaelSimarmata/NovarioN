


_mf160 = os.path.join(W, 'AndroidManifest.xml')
_s160 = rd(_mf160)
_old160 = ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
           'android:minHeight="108.0dip" android:minWidth="108.0dip"/>')
_new160 = ('<layout android:defaultHeight="108.0dip" android:defaultWidth="192.0dip" '
           'android:minHeight="108.0dip" android:minWidth="108.0dip"/>')
if _s160.count(_new160) == 1 and _s160.count(_old160) == 0:
    LOG.append('OK 160-pip manifest <layout> already 192x108 default / 108x108 min (idempotent, no change)')
else:
    assert _s160.count(_old160) == 1, \
        '160-pip manifest <layout> anchor count %d (patch159_pip must run first)' % _s160.count(_old160)
    assert _s160.count(_new160) == 0, '160-pip manifest <layout> already shrunk (double patch?)'
    _s160 = _s160.replace(_old160, _new160, 1)
    wr(_mf160, _s160)
    LOG.append('OK 160-pip manifest MainActivity <layout> default 420x700 -> 192x108dip, min stays 108x108dip (PiP mini-sized, no new permission)')
