


_mf159 = os.path.join(W, 'AndroidManifest.xml')
_s159 = rd(_mf159)
_old159 = ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
           'android:minHeight="320.0dip" android:minWidth="280.0dip"/>')
_new159 = ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
           'android:minHeight="108.0dip" android:minWidth="108.0dip"/>')
assert _s159.count(_new159) == 0, '159-pip manifest <layout> already shrunk (double patch?)'
assert _s159.count(_old159) == 1, '159-pip manifest <layout> anchor count %d' % _s159.count(_old159)
_s159 = _s159.replace(_old159, _new159, 1)
wr(_mf159, _s159)
LOG.append('OK 159-pip manifest MainActivity <layout> min 280x320 -> 108x108dip (PiP mini-sized, no new permission)')
