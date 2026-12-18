


_mf161 = os.path.join(W, 'AndroidManifest.xml')
_s161 = rd(_mf161)
assert _s161.count('android:supportsPictureInPicture="true"') == 1, \
    '161-pip manifest supportsPictureInPicture count %d (patch158_pip must run first)' \
    % _s161.count('android:supportsPictureInPicture="true"')
_new161 = ('<layout android:defaultHeight="108.0dip" android:defaultWidth="192.0dip" '
           'android:minHeight="108.0dip" android:minWidth="108.0dip"/>')
_olds161 = [

    ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
     'android:minHeight="108.0dip" android:minWidth="108.0dip"/>'),

    ('<layout android:defaultHeight="700.0dip" android:defaultWidth="420.0dip" '
     'android:minHeight="320.0dip" android:minWidth="280.0dip"/>'),
]
if _s161.count(_new161) == 1:
    LOG.append('OK 161-pip manifest <layout> already 192x108 default / 108x108 min + supportsPiP (idempotent, no change)')
else:
    _hit161 = [o for o in _olds161 if _s161.count(o) == 1]
    assert len(_hit161) == 1, \
        '161-pip manifest <layout> anchor not found (counts new=%d olds=%s)' \
        % (_s161.count(_new161), [_s161.count(o) for o in _olds161])
    _s161 = _s161.replace(_hit161[0], _new161, 1)
    wr(_mf161, _s161)
    LOG.append('OK 161-pip manifest MainActivity <layout> -> default 192x108dip, min 108x108dip (PiP mini-sized, no new permission)')
