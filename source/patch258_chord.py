# 258 chord accuracy guard (Nova: Teardrop uniform Fm-Ab-Eb-Bbm stamp).
# Read-only/idempotent: asserts prompt has no concrete example to copy, quality
# gate + corrective retry wired, cache v3/prompt-version invalidation, AI label
# + original-only invariants. No smali, no new permissions, no chord-site scrape.
_ch258 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv160Chord.java'), encoding='utf-8').read()
_pu258 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv163ChordPure.java'), encoding='utf-8').read()
for _n in ['PROMPT_VERSION = 4', 'NEVER STAMPED WHOLE ONTO EVERY LINE',
           'aiPromptCorrective', 'public static boolean suspicious(',
           'public static void sanitize(', 'chooseBetter', '"v4\\nPV: "',
           'never simplify, never transpose, never capo']:
    assert _n in _pu258, '258-chord pure missing ' + _n
for _bad in ['Fm,Ab,Eb,Bbm', 'KEY: Fm', 'ultimate-guitar', 'chordify', 'https://']:
    assert _bad not in _pu258, '258-chord banned in pure: ' + _bad
for _n in ['Nv163ChordPure.aiPromptCorrective(title, artist, texts, grounding)',
           'Nv163ChordPure.chooseBetterRef(made, second, texts, refKey)',
           'Chord dibuat AI, bisa tidak akurat', 'forceOriginal()']:
    assert _n in _ch258, '258-chord wiring missing ' + _n
for _bad in ['ch160_transpos', 'ch160_capo', 'ch160_simple']:
    assert _bad not in _ch258, '258-chord transform UI back: ' + _bad
LOG.append('258 chord accuracy guard ok')
