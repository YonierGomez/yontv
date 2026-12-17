package com.yontv.app.data

/**
 * Contenido de libre distribución (Blender Foundation, CC-BY) y streams públicos
 * de prueba o de emisoras que publican su señal en abierto.
 */
object DemoCatalog {

    private const val WIKI = "https://upload.wikimedia.org/wikipedia/commons"

    private const val BBB_STREAM = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    private const val ED_STREAM = "https://download.blender.org/ED/elephantsdream-720-h264-st-aac.mov"
    private const val SINTEL_STREAM = "https://download.blender.org/durian/trailer/sintel_trailer-720p.mp4"
    private const val TOS_STREAM =
        "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8"
    private const val ANGEL_STREAM = "https://storage.googleapis.com/shaka-demo-assets/angel-one-hls/hls.m3u8"
    private const val BIPBOP_STREAM =
        "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"
    private const val MUX_TEST_STREAM = "https://test-streams.mux.dev/test_001/stream.m3u8"
    private const val SHAKA_TS_STREAM = "https://storage.googleapis.com/shaka-demo-assets/apple-advanced-stream-ts/master.m3u8"

    private const val BBB_POSTER = "$WIKI/thumb/c/c5/Big_buck_bunny_poster_big.jpg/500px-Big_buck_bunny_poster_big.jpg"
    private const val BBB_BACKDROP =
        "$WIKI/thumb/2/2b/Big.Buck.Bunny.-.Frank.Rinky.Gimera.png/1280px-Big.Buck.Bunny.-.Frank.Rinky.Gimera.png"
    private const val BBB_FOREST = "$WIKI/6/69/Big_Buck_Bunny_-_forest.jpg"
    private const val ED_POSTER = "$WIKI/thumb/b/b9/Elephants_Dream_s8_proog.jpg/960px-Elephants_Dream_s8_proog.jpg"
    private const val ED_BACKDROP = "$WIKI/thumb/e/e8/Elephants_Dream_s5_both.jpg/1280px-Elephants_Dream_s5_both.jpg"
    private const val ED_MACHINE = "$WIKI/0/0c/Elephants_Dream_Machine.jpg"
    private const val SINTEL_POSTER = "$WIKI/thumb/8/8f/Sintel_poster.jpg/500px-Sintel_poster.jpg"
    private const val SINTEL_BACKDROP =
        "$WIKI/thumb/2/20/Character_Sintel-clothes-1b.png/1280px-Character_Sintel-clothes-1b.png"
    private const val TOS_POSTER = "$WIKI/thumb/7/70/Tos-poster.png/500px-Tos-poster.png"

    private val bigBuckBunny = Content(
        id = "bbb",
        title = "Big Buck Bunny",
        kind = ContentKind.MOVIE,
        description = "Un conejo gigante y bonachón decide darles una lección a tres roedores abusivos " +
            "que no paran de arruinarle el día en el bosque. El clásico cortometraje abierto del Blender Institute.",
        year = 2008,
        genres = listOf("Animación", "Comedia"),
        durationMin = 10,
        rating = "TP",
        posterUrl = BBB_POSTER,
        backdropUrl = BBB_BACKDROP,
        streamUrl = BBB_STREAM,
        accent = 0xFF30D158,
        featured = true,
    )

    private val elephantsDream = Content(
        id = "elephants-dream",
        title = "Elephants Dream",
        kind = ContentKind.MOVIE,
        description = "Emo y Proog recorren una máquina infinita y laberíntica que parece tener voluntad propia. " +
            "La primera película abierta de la historia, creada íntegramente con software libre.",
        year = 2006,
        genres = listOf("Ciencia ficción", "Surrealismo"),
        durationMin = 11,
        rating = "+7",
        posterUrl = ED_POSTER,
        backdropUrl = ED_BACKDROP,
        streamUrl = ED_STREAM,
        accent = 0xFFFF9F0A,
        featured = true,
    )

    private val sintel = Content(
        id = "sintel",
        title = "Sintel",
        kind = ContentKind.MOVIE,
        description = "Una joven guerrera atraviesa tierras hostiles en busca de Scales, el pequeño dragón " +
            "al que rescató y crió. Tráiler oficial del cortometraje épico del Blender Institute.",
        year = 2010,
        genres = listOf("Fantasía", "Aventura"),
        durationMin = 1,
        rating = "+12",
        posterUrl = SINTEL_POSTER,
        backdropUrl = SINTEL_BACKDROP,
        streamUrl = SINTEL_STREAM,
        accent = 0xFFFF453A,
        featured = true,
    )

    private val tearsOfSteel = Content(
        id = "tears-of-steel",
        title = "Tears of Steel",
        kind = ContentKind.MOVIE,
        description = "En una Ámsterdam futurista, un grupo de científicos y guerreros intenta salvar al mundo " +
            "de unos robots destructivos recreando un momento clave del pasado.",
        year = 2012,
        genres = listOf("Ciencia ficción", "Acción"),
        durationMin = 12,
        rating = "+12",
        posterUrl = TOS_POSTER,
        backdropUrl = TOS_POSTER,
        streamUrl = TOS_STREAM,
        accent = 0xFF64D2FF,
        featured = true,
    )

    private val angelOne = Content(
        id = "angel-one",
        title = "Angel One",
        kind = ContentKind.MOVIE,
        description = "Clip de demostración del reproductor Shaka con varias pistas de audio y calidad adaptable.",
        year = 2016,
        genres = listOf("Pruebas técnicas"),
        durationMin = 1,
        rating = "TP",
        streamUrl = ANGEL_STREAM,
        accent = 0xFFBF5AF2,
    )

    private val bipBop = Content(
        id = "bipbop",
        title = "BipBop HLS",
        kind = ContentKind.MOVIE,
        description = "Stream de referencia de Apple en HLS con fMP4 y varias calidades. " +
            "Ideal para comprobar la calidad adaptable del reproductor.",
        year = 2017,
        genres = listOf("Pruebas técnicas"),
        durationMin = 30,
        rating = "TP",
        streamUrl = BIPBOP_STREAM,
        accent = 0xFF5E5CE6,
    )

    private val blenderSeries = Content(
        id = "blender-open-movies",
        title = "Blender Open Movies",
        kind = ContentKind.SERIES,
        description = "Antología de los cortometrajes abiertos del Blender Institute: animación, fantasía y " +
            "ciencia ficción hechas con software libre y publicadas bajo Creative Commons.",
        year = 2006,
        genres = listOf("Animación", "Antología"),
        rating = "+7",
        posterUrl = ED_MACHINE,
        backdropUrl = BBB_FOREST,
        accent = 0xFFFFD60A,
        featured = true,
        episodes = listOf(
            Episode("bom-1", 1, "Elephants Dream", elephantsDream.description, 11, ED_STREAM, ED_BACKDROP),
            Episode("bom-2", 2, "Big Buck Bunny", bigBuckBunny.description, 10, BBB_STREAM, BBB_BACKDROP),
            Episode("bom-3", 3, "Sintel (tráiler)", sintel.description, 1, SINTEL_STREAM, SINTEL_BACKDROP),
            Episode("bom-4", 4, "Tears of Steel", tearsOfSteel.description, 12, TOS_STREAM, TOS_POSTER),
        ),
    )

    private val streamingLab = Content(
        id = "streaming-lab",
        title = "Laboratorio de Streaming",
        kind = ContentKind.SERIES,
        description = "Una colección de streams de referencia de Apple, Mux y Shaka para probar HLS, " +
            "calidad adaptable, varias pistas de audio y distintos contenedores.",
        year = 2024,
        genres = listOf("Tecnología"),
        rating = "TP",
        accent = 0xFF5E5CE6,
        episodes = listOf(
            Episode("lab-1", 1, "Mux · Prueba HLS", "Stream HLS de prueba de Mux.", 10, MUX_TEST_STREAM),
            Episode("lab-2", 2, "Apple · BipBop fMP4", bipBop.description, 30, BIPBOP_STREAM),
            Episode("lab-3", 3, "Shaka · Angel One", angelOne.description, 1, ANGEL_STREAM),
            Episode("lab-4", 4, "Shaka · HLS con MPEG-TS", "Stream avanzado de Apple empaquetado en MPEG-TS.", 30, SHAKA_TS_STREAM),
        ),
    )

    private const val IA = "https://archive.org"

    private fun classic(
        id: String, title: String, description: String, year: Int, genre: String,
        durationMin: Int, rating: String, item: String, file: String, accent: Long,
    ) = Content(
        id = id,
        title = title,
        kind = ContentKind.MOVIE,
        description = description,
        year = year,
        genres = listOf(CLASSIC, genre),
        durationMin = durationMin,
        rating = rating,
        posterUrl = "$IA/services/img/$item",
        backdropUrl = "$IA/services/img/$item",
        streamUrl = "$IA/download/$item/$file",
        accent = accent,
        source = "Dominio público · Archive.org",
    )

    private val classicMovies = listOf(
        classic(
            "night-of-the-living-dead", "Night of the Living Dead",
            "Los muertos vuelven a la vida y un grupo de desconocidos se refugia en una granja de Pensilvania. " +
                "El clásico de George A. Romero que inventó el cine de zombis moderno, en dominio público.",
            1968, "Terror", 96, "+16",
            "1968-night-of-the-living-dead", "Night%20of%20the%20Living%20Dead%20%281968%29%20English.mp4", 0xFF8E8E93,
        ),
        classic(
            "plan-9", "Plan 9 from Outer Space",
            "Unos alienígenas resucitan a los muertos para detener a la humanidad. La película de Ed Wood " +
                "conocida como «la peor de la historia», convertida en clásico de culto de dominio público.",
            1959, "Ciencia ficción", 79, "TP",
            "film-plan-9-from-outer-space", "FILM---%20PLAN%209%20FROM%20OUTER%20SPACE.mp4", 0xFFFFD60A,
        ),
        classic(
            "doa", "D.O.A.",
            "Un contable envenenado tiene horas de vida para descubrir quién lo mató y por qué. " +
                "Cine negro en estado puro, en dominio público.",
            1949, "Cine negro", 83, "+12",
            "doa-1950_202506", "DOA%201950.mp4", 0xFF5E5CE6,
        ),
        classic(
            "nosferatu", "Nosferatu",
            "El conde Orlok viaja a Alemania sembrando la peste. La primera gran adaptación del mito vampírico, " +
                "dirigida por F. W. Murnau en la era del cine mudo. Dominio público.",
            1922, "Terror", 94, "+12",
            "nosferatu-1922_202611", "nosferatu%20%281922%29.mp4", 0xFFBF5AF2,
        ),
        classic(
            "charade", "Charade",
            "Una viuda en París descubre que su marido escondía una fortuna robada y que todos la persiguen. " +
                "Cary Grant y Audrey Hepburn en el suspense más elegante de los sesenta. Dominio público.",
            1963, "Suspense", 113, "TP",
            "charade_fhd", "charade_fhd.mp4", 0xFFFF9F0A,
        ),
        classic(
            "his-girl-friday", "His Girl Friday",
            "Un editor hará lo que sea para que su exmujer y mejor reportera no lo deje por otro. " +
                "La comedia de diálogos más rápidos de Howard Hawks, con Cary Grant y Rosalind Russell. Dominio público.",
            1940, "Comedia", 92, "TP",
            "HisGirlFriday", "MoviePowderPresentsHisGirlFriday_512kb.mp4", 0xFF30D158,
        ),
    )

    private fun live(id: String, title: String, category: String, url: String, accent: Long, description: String) =
        Content(
            id = id,
            title = title,
            kind = ContentKind.LIVE,
            description = description,
            genres = listOf(category),
            streamUrl = url,
            accent = accent,
            source = "Señal pública en abierto",
        )

    private const val CLASSIC = "Cine clásico"
    private const val NEWS_ES = "Noticias en español"
    private const val NEWS_WORLD = "Noticias internacionales"

    private val liveChannels = listOf(
        live(
            "dw-es", "DW Español", NEWS_ES,
            "https://dwamdstream104.akamaized.net/hls/live/2015530/dwstream104/index.m3u8", 0xFF0A84FF,
            "Deutsche Welle en español: noticias y documentales para América Latina.",
        ),
        live(
            "rtve-24h", "Canal 24 Horas", NEWS_ES,
            "https://ztnr.rtve.es/ztnr/1694255.m3u8", 0xFFFF453A,
            "El canal de noticias continuas de Radiotelevisión Española.",
        ),
        live(
            "aljazeera-en", "Al Jazeera English", NEWS_WORLD,
            "https://live-hls-apps-aje-fa.getaj.net/AJE/index.m3u8", 0xFFFF9F0A,
            "International news and current affairs from Doha.",
        ),
        live(
            "nhk-world", "NHK World Japan", NEWS_WORLD,
            "https://masterpl.hls.nhkworld.jp/hls/w/live/smarttv.m3u8", 0xFFBF5AF2,
            "The international service of Japan's public broadcaster.",
        ),
        live(
            "trt-world", "TRT World", NEWS_WORLD,
            "https://tv-trtworld.medya.trt.com.tr/master.m3u8", 0xFFFF375F,
            "Global news from Istanbul, in English.",
        ),
        live(
            "dw-de", "DW Deutsch", NEWS_WORLD,
            "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8", 0xFF0060AA,
            "Deutsche Welle auf Deutsch.",
        ),
        live(
            "dw-docs", "DW Internacional", NEWS_WORLD,
            "https://dwamdstream103.akamaized.net/hls/live/2015526/dwstream103/index.m3u8", 0xFF004E88,
            "Deutsche Welle: documentales y actualidad internacional.",
        ),
        live(
            "senal-colombia", "Señal Colombia", "Televisión pública",
            "https://streaming.rtvc.gov.co/TV_Senal_Colombia_live/smil:live.smil/playlist.m3u8", 0xFF64D2FF,
            "El canal público de RTVC: cultura, noticias y entretenimiento de Colombia.",
        ),
        live(
            "france24-en", "France 24 English", NEWS_WORLD,
            "https://live.france24.com/hls/live/2037218/F24_EN_HI_HLS/master_500.m3u8", 0xFF0060AA,
            "International news from Paris, in English.",
        ),
        live(
            "bloomberg-us", "Bloomberg TV", "Negocios",
            "https://bloomberg.com/media-manifest/streams/us.m3u8", 0xFF0A84FF,
            "Business and markets news, live from New York.",
        ),
    )

    val items: List<Content> = listOf(
        bigBuckBunny, elephantsDream, sintel, tearsOfSteel, angelOne, bipBop,
        blenderSeries, streamingLab,
    ) + classicMovies + liveChannels
}
