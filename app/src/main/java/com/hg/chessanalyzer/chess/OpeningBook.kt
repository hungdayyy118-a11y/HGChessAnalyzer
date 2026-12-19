package com.hg.chessanalyzer.chess

import com.github.bhlangonijr.chesslib.Board

/**
 * Small built-in opening book (about 50 main lines, offline). A move is "Book" when the position
 * after it is reached by one of these lines. Not a full ECO database.
 * Lines are ordered general -> specific; the first line to reach a position names it.
 */
object OpeningBook {
    private val lines = listOf(
        "King's Pawn Game" to "e4",
        "Open Game" to "e4 e5",
        "King's Knight Opening" to "e4 e5 Nf3",
        "Open Game: Knight Defends" to "e4 e5 Nf3 Nc6",
        "Ruy Lopez" to "e4 e5 Nf3 Nc6 Bb5",
        "Ruy Lopez: Morphy Defense" to "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6",
        "Ruy Lopez: Closed" to "e4 e5 Nf3 Nc6 Bb5 a6 Ba4 Nf6 O-O Be7 Re1 b5 Bb3 d6 c3 O-O",
        "Italian Game" to "e4 e5 Nf3 Nc6 Bc4",
        "Italian Game: Giuoco Piano" to "e4 e5 Nf3 Nc6 Bc4 Bc5 c3 Nf6 d3 d6",
        "Italian Game: Two Knights Defense" to "e4 e5 Nf3 Nc6 Bc4 Nf6 Ng5 d5 exd5 Nxd5",
        "Scotch Game" to "e4 e5 Nf3 Nc6 d4 exd4 Nxd4 Nf6 Nc3 Bb4",
        "Petrov's Defense" to "e4 e5 Nf3 Nf6 Nxe5 d6 Nf3 Nxe4 d4 d5",
        "King's Gambit Accepted" to "e4 e5 f4 exf4 Nf3 g5 h4 g4 Ne5",
        "Vienna Game" to "e4 e5 Nc3 Nf6 f4 d5",
        "Sicilian Defense" to "e4 c5",
        "Sicilian Defense: Open" to "e4 c5 Nf3 d6 d4 cxd4 Nxd4",
        "Sicilian Defense: Najdorf" to "e4 c5 Nf3 d6 d4 cxd4 Nxd4 Nf6 Nc3 a6 Be3 e5 Nb3 Be6",
        "Sicilian Defense: Classical" to "e4 c5 Nf3 Nc6 d4 cxd4 Nxd4 Nf6 Nc3 d6 Bg5 e6 Qd2 a6",
        "Sicilian Defense: Sveshnikov" to "e4 c5 Nf3 Nc6 d4 cxd4 Nxd4 Nf6 Nc3 e5 Ndb5 d6 Bg5 a6 Na3 b5",
        "Sicilian Defense: Kan" to "e4 c5 Nf3 e6 d4 cxd4 Nxd4 a6 Bd3 Nc6",
        "Sicilian Defense: Alapin" to "e4 c5 c3 d5 exd5 Qxd5 d4 Nf6 Nf3 e6",
        "French Defense" to "e4 e6 d4 d5",
        "French Defense: Classical" to "e4 e6 d4 d5 Nc3 Nf6 Bg5 Be7 e5 Nfd7",
        "French Defense: Advance" to "e4 e6 d4 d5 e5 c5 c3 Nc6 Nf3 Qb6",
        "French Defense: Winawer" to "e4 e6 d4 d5 Nc3 Bb4 e5 c5 a3 Bxc3+ bxc3 Ne7",
        "Caro-Kann Defense" to "e4 c6 d4 d5",
        "Caro-Kann Defense: Classical" to "e4 c6 d4 d5 Nc3 dxe4 Nxe4 Bf5 Ng3 Bg6 h4 h6 Nf3 Nd7",
        "Caro-Kann Defense: Advance" to "e4 c6 d4 d5 e5 Bf5 Nf3 e6 Be2 c5",
        "Scandinavian Defense" to "e4 d5 exd5 Qxd5 Nc3 Qa5 d4 Nf6 Nf3 c6",
        "Pirc Defense" to "e4 d6 d4 Nf6 Nc3 g6 Nf3 Bg7",
        "Modern Defense" to "e4 g6 d4 Bg7 Nc3 d6",
        "Alekhine's Defense" to "e4 Nf6 e5 Nd5 d4 d6 Nf3 Bg4",
        "Queen's Pawn Game" to "d4 d5",
        "Queen's Gambit" to "d4 d5 c4",
        "Queen's Gambit Declined" to "d4 d5 c4 e6 Nc3 Nf6 Bg5 Be7 e3 O-O Nf3 h6 Bh4 b6",
        "Queen's Gambit Accepted" to "d4 d5 c4 dxc4 Nf3 Nf6 e3 e6 Bxc4 c5 O-O a6",
        "Slav Defense" to "d4 d5 c4 c6 Nf3 Nf6 Nc3 dxc4 a4 Bf5 e3 e6 Bxc4 Bb4",
        "London System" to "d4 d5 Bf4 Nf6 e3 c5 c3 Nc6 Nd2 e6 Ngf3 Bd6",
        "Indian Defense" to "d4 Nf6",
        "Indian Game" to "d4 Nf6 c4",
        "King's Indian Defense" to "d4 Nf6 c4 g6 Nc3 Bg7 e4 d6 Nf3 O-O Be2 e5 O-O Nc6",
        "Grunfeld Defense" to "d4 Nf6 c4 g6 Nc3 d5 cxd5 Nxd5 e4 Nxc3 bxc3 Bg7 Nf3 c5",
        "Nimzo-Indian Defense" to "d4 Nf6 c4 e6 Nc3 Bb4 e3 O-O Bd3 d5 Nf3 c5 O-O Nc6",
        "Queen's Indian Defense" to "d4 Nf6 c4 e6 Nf3 b6 g3 Bb7 Bg2 Be7 O-O O-O",
        "Dutch Defense" to "d4 f5 g3 Nf6 Bg2 g6 Nf3 Bg7 O-O O-O",
        "English Opening" to "c4",
        "English Opening: Symmetrical" to "c4 c5 Nc3 Nc6 g3 g6 Bg2 Bg7",
        "English Opening: King's English" to "c4 e5 Nc3 Nf6 Nf3 Nc6 g3 d5 cxd5 Nxd5 Bg2 Nb6",
        "Reti Opening" to "Nf3 d5 g3 Nf6 Bg2 c6 O-O Bg4 d3 Nbd7",
    )

    /** Position key (FEN without move counters) -> opening name. */
    val names: Map<String, String> by lazy {
        val map = HashMap<String, String>()
        for ((name, line) in lines) {
            runCatching {
                val b = Board()
                for (tok in line.split(" ")) {
                    val legal = b.legalMoves()
                    val m = legal.first { Chess.san(b, it, legal, false) == tok.trimEnd('+') }
                    b.doMove(m)
                    map.putIfAbsent(Chess.key(b.fen), name)
                }
            }
        }
        map
    }

    fun nameFor(fen: String): String? = names[Chess.key(fen)]
}
