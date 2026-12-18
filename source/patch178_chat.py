# NovarioN 1.23 r22 worker D task 13: IG-style DM chat redesign.
# exec'd from patch137.py (globals: B, W, rd, LOG, os). Guard-only, idempotent:
# the work itself is own-code Java (Nv178Chat/Nv178ChatPure + Nv113Chat/Nv113ChatAct/Nv113Page),
# no smali edits, no manifest/permission change (stays 19), no Firebase rules change.
# Transport = existing profiles/{u}/mail mailbox (rules 1.27: text<=2000, song<=2000, type msg/del):
# media as base64 chunks (<=48 docs), reactions/location as song-field envelopes.
import os as _os178

def _rd178(rel):
    return open(_os178.path.join(B, rel), encoding='utf-8').read()

_J178 = 'java/com/novarion/app/nv/'
_pure178 = _rd178(_J178 + 'Nv178ChatPure.java')
_chat178 = _rd178(_J178 + 'Nv178Chat.java')
_dm178 = _rd178(_J178 + 'Nv113Chat.java')
_act178 = _rd178(_J178 + 'Nv113ChatAct.java')
_page178 = _rd178(_J178 + 'Nv113Page.java')

assert 'public final class Nv178ChatPure' in _pure178, '178: Nv178ChatPure not public'
assert 'public final class Nv178Chat' in _chat178, '178: Nv178Chat not public'
assert 'MAX_CHUNKS = 48' in _pure178 and 'CHUNK_B64 = 1800' in _pure178, '178: chunk caps changed'

# header: flag=pin, face=Listen Together, active status; no camera button/intent
for _n178 in ['togglePin', 'listenTogether()', 'ch178_active', 'ch178_pin', 'ch178_lt']:
    assert _n178 in _act178, '178: header missing ' + _n178
for _bad178 in ['IMAGE_CAPTURE', 'MediaStore.ACTION']:
    assert _bad178 not in _act178 and _bad178 not in _chat178, '178: camera entry found ' + _bad178
assert 'createRoom' in _chat178, '178: LT room creation missing'

# composer: + attach, sticker, mic voice, gallery picker, send while typing
for _n178 in ['attachSheet', 'stickerSheet', 'startRec', 'ACTION_OPEN_DOCUMENT', 'RECORD_AUDIO',
              'sendLocation', 'locationSheet']:
    assert _n178 in _act178, '178: composer missing ' + _n178

# transport + data safety: chunked media, reactions, pin order, DB v2 additive migration,
# delivered mail still deleted from Firestore, 30-day cleanup covers chunk docs
for _n178 in ['sendMedia', 'storeChunk', 'sendReaction', 'applyReaction', 'chunkMailIds',
              'deleteMail(me, m.id)', 'ORDER BY pinned DESC, last DESC', 'purgeOldChunks']:
    assert _n178 in _dm178, '178: dm missing ' + _n178
assert 'super(c, "nv113chat.db", null, 2)' in _dm178, '178: db v2 missing'

# list: pinned flag + long-press pin; song card carries sender caption
assert 'p.pinned' in _page178 and 'togglePin(p.id)' in _page178, '178: list pin missing'
assert 'caption.length() > 0 ? caption : null' in _act178, '178: song caption missing'

# no location permission use anywhere in chat (manual place/coords only, explicit send tap)
for _bad178 in ['ACCESS_FINE_LOCATION', 'ACCESS_COARSE_LOCATION', 'getLastKnownLocation']:
    assert _bad178 not in _act178 and _bad178 not in _chat178 and _bad178 not in _dm178, '178: location access ' + _bad178

LOG.append('OK 178 chat: IG DM redesign (pin flag, LT face, media/voice/location/reactions/stickers, no camera, 19 permissions)')
