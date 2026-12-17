package com.example.quran.core.scene.painted

import com.example.quran.core.download.model.PackFile

// Written by Code/Development/Design/Home_Landscapes/import_into_app.py from Quran_Resources' Code/Landscapes/selection.json: change it there, then run the script.

/**
 * The painted Home landscapes (owner, 2026-12-17): each a shader of our designer's, most with a painting and some with a guide whose channels the shader reads as data
 * (skyline, water, metalwork). Every file is pinned by fingerprint, size and SHA-256; a repainted scene is a new file and a new pin, never a change under an old name.
 * [fragment] is its shader in the app's files (home_landscapes/), [width] × [height] the exact size of both images. A landscape with no [painting] draws from its
 * shader alone and needs no download.
 */
enum class PaintedLandscape(val id: String, val fragment: String, val width: Int, val height: Int, val painting: PackFile?, val guide: PackFile?) {
    Coast("coast", "coast.frag", 864, 1821,
        painting = PackFile("$ORIGIN/coast/4438d4d17e60.webp", "$FOLDER/coast/4438d4d17e60.webp", "4438d4d17e602e8a2a96cf57af253a43da6c3aafbb96a26ee0a5a905b572565b", 259696L),
        guide = PackFile("$ORIGIN/coast/dcc36f1429df.webp", "$FOLDER/coast/dcc36f1429df.webp", "dcc36f1429df7f5aabfecd48a648e73b21c80bcb44a8bc61865dbac60fe4a6d3", 4812L)),
    Courtyard("courtyard", "courtyard.frag", 863, 1823,
        painting = PackFile("$ORIGIN/courtyard/13ac249f10c9.webp", "$FOLDER/courtyard/13ac249f10c9.webp", "13ac249f10c91bd22d9fb2b2996d1c694d70ef9698384edfb695d2c0ee8289bf", 302910L),
        guide = PackFile("$ORIGIN/courtyard/e1dcfde6c6dc.webp", "$FOLDER/courtyard/e1dcfde6c6dc.webp", "e1dcfde6c6dcbe202b7136cc47543b731c8001aaac9ed71b93e634a2954fdac2", 7182L)),
    Dunes("dunes", "dunes.frag", 863, 1823,
        painting = PackFile("$ORIGIN/dunes/e10f39d0b8ff.webp", "$FOLDER/dunes/e10f39d0b8ff.webp", "e10f39d0b8ff8df79da96517475d7428076b8c844d1a599fad15eb4542319ae1", 116946L),
        guide = null),
    Ebru("ebru", "ebru.frag", width = 0, height = 0, painting = null, guide = null),
    Grotto("grotto", "grotto.frag", 862, 1824,
        painting = PackFile("$ORIGIN/grotto/1aa4501f7867.webp", "$FOLDER/grotto/1aa4501f7867.webp", "1aa4501f786726e91bb3779b4394ddbe45c163806a970c187d77bf372715e1bd", 211456L),
        guide = null),
    Lattice("lattice", "lattice.frag", 862, 1824,
        painting = PackFile("$ORIGIN/lattice/7e07253471b6.webp", "$FOLDER/lattice/7e07253471b6.webp", "7e07253471b6bba625701142444fef2213e94ba1e3cb53c38668765c74252191", 274114L),
        guide = null),
    Moon("moon", "moon.frag", 862, 1825,
        painting = PackFile("$ORIGIN/moon/28f16f108a48.webp", "$FOLDER/moon/28f16f108a48.webp", "28f16f108a484535ca602282bf1a6c560d52bdb3aaccc96b71ef4980acdfb30c", 90856L),
        guide = null),
    Oasis("oasis", "oasis.frag", 863, 1823,
        painting = PackFile("$ORIGIN/oasis/f2da79049ed5.webp", "$FOLDER/oasis/f2da79049ed5.webp", "f2da79049ed5fa13e38325385752c365b1aab399ae55a7a789141dcb41fd5e72", 327224L),
        guide = PackFile("$ORIGIN/oasis/eb035325de66.webp", "$FOLDER/oasis/eb035325de66.webp", "eb035325de66a5fd693215e9e262cf64ce2367dc00d736a463ace260fa7780fb", 3162L)),
    Olive("olive", "olive.frag", 862, 1825,
        painting = PackFile("$ORIGIN/olive/0c3a38e60069.webp", "$FOLDER/olive/0c3a38e60069.webp", "0c3a38e60069b2a94c1336d43ae8b4a9c2168bd6ca79e70b7df516b5c8746886", 368054L),
        guide = null),
    Rain("rain", "rain.frag", 863, 1823,
        painting = PackFile("$ORIGIN/rain/9a9d0b5d51d5.webp", "$FOLDER/rain/9a9d0b5d51d5.webp", "9a9d0b5d51d5ca2ccee0fc9f6e9271ae2a29deaeccaef72c9515c9e6bac5651d", 49142L),
        guide = null),
    Stillwater("stillwater", "stillwater.frag", 863, 1823,
        painting = PackFile("$ORIGIN/stillwater/a71989f117a8.webp", "$FOLDER/stillwater/a71989f117a8.webp", "a71989f117a8420c028cf8f425873517da4d4462a2fca826c0671ac0568602e3", 197528L),
        guide = PackFile("$ORIGIN/stillwater/2dea7cbf23b3.webp", "$FOLDER/stillwater/2dea7cbf23b3.webp", "2dea7cbf23b3e76b47e74b7ad13e76800655ebab79d9ad3d32ffdb84b8707ec1", 5360L)),
    Tornado("tornado", "tornado.frag", 862, 1824,
        painting = PackFile("$ORIGIN/tornado/f2748ed0b697.webp", "$FOLDER/tornado/f2748ed0b697.webp", "f2748ed0b6975103b0b2dfa021f3b88153c3371414e1fd862d41995d930f24fa", 130784L),
        guide = null);
}

private const val ORIGIN = "https://assets.tatmain.javedab.com/landscapes"
private const val FOLDER = "Pictures/Landscapes"
