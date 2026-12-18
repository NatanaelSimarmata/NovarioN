# 259 chord web-reference guard (Nova 1.35: Treat You Better Am capo key vs
# sourced Bbm). Read-only/idempotent: asserts the pre-AI official-web lookup
# (Wikipedia CC BY-SA -> MusicBrainz/AcousticBrainz CC0 estimate), grounded
# prompts, key validation/correction, cache v4/PV4, AI label + original-only
# invariants, and that no rejected source (Hooktheory/Tunebat/Musicstax/
# GetSong/chord sites) is wired in. No smali, no new permissions.
_ch259 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv160Chord.java'), encoding='utf-8').read()
_pu259 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv163ChordPure.java'), encoding='utf-8').read()
_rf259 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv259ChordRef.java'), encoding='utf-8').read()
_rp259 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv259ChordRefPure.java'), encoding='utf-8').read()
for _n in ['PROMPT_VERSION = 4', 'CAPO TRAP', 'public static boolean applyReference(',
           'public static boolean needsRetryRef(', 'chooseBetterRef', '"v4\\nPV: "',
           'REF: ', 'never simplify, never transpose, never capo']:
    assert _n in _pu259, '259-chord pure missing ' + _n
for _n in ['wikipedia.org/w/api.php', 'musicbrainz.org/ws/2/recording/',
           'acousticbrainz.org/api/v1/', 'User-Agent', 'public static Nv259ChordRefPure.Ref lookup(']:
    assert _n in _rf259, '259-chord ref missing ' + _n
for _n in ['public static Ref parseWiki(', 'public static String grounding(',
           'public static Cand chooseRecording(', 'CC BY-SA', 'CC0']:
    assert _n in _rp259, '259-chord refpure missing ' + _n
for _n in ['Nv259ChordRef.lookup(title, artist, durSec)',
           'Nv163ChordPure.aiPrompt(title, artist, texts, grounding)',
           'Nv163ChordPure.applyReference(made, refKey, refTrusted)',
           'ch259_key_wiki', 'ch259_key_ab', 'ch259_key_none',
           'Chord dibuat AI, bisa tidak akurat', 'forceOriginal()']:
    assert _n in _ch259, '259-chord wiring missing ' + _n
for _bad in ['ultimate-guitar', 'chordify', 'e-chords', 'hooktheory', 'tunebat',
             'musicstax', 'getsongbpm', 'getsongkey']:
    assert _bad not in _rf259.lower(), '259-chord rejected source wired: ' + _bad
    assert _bad not in _pu259.lower(), '259-chord rejected source in pure: ' + _bad
for _bad in ['ch160_transpos', 'ch160_capo', 'ch160_simple']:
    assert _bad not in _ch259, '259-chord transform UI back: ' + _bad
LOG.append('259 chord web-reference guard ok')
