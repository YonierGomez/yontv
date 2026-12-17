import type { Content, Episode } from "./types";

// Contenido de libre distribución (Blender Foundation, CC-BY), streams públicos de prueba
// y emisoras que publican su señal en abierto. El mismo catálogo que la app de Android.

const WIKI = "https://upload.wikimedia.org/wikipedia/commons";

const BBB_STREAM = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8";
const ED_STREAM = "https://download.blender.org/ED/elephantsdream-720-h264-st-aac.mov";
const SINTEL_STREAM = "https://download.blender.org/durian/trailer/sintel_trailer-720p.mp4";
const TOS_STREAM =
  "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8";
const ANGEL_STREAM = "https://storage.googleapis.com/shaka-demo-assets/angel-one-hls/hls.m3u8";
const BIPBOP_STREAM =
  "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8";
const MUX_TEST_STREAM = "https://test-streams.mux.dev/test_001/stream.m3u8";
const SHAKA_TS_STREAM = "https://storage.googleapis.com/shaka-demo-assets/apple-advanced-stream-ts/master.m3u8";

const BBB_POSTER = `${WIKI}/thumb/c/c5/Big_buck_bunny_poster_big.jpg/500px-Big_buck_bunny_poster_big.jpg`;
const BBB_BACKDROP = `${WIKI}/thumb/2/2b/Big.Buck.Bunny.-.Frank.Rinky.Gimera.png/1280px-Big.Buck.Bunny.-.Frank.Rinky.Gimera.png`;
const BBB_FOREST = `${WIKI}/6/69/Big_Buck_Bunny_-_forest.jpg`;
const ED_POSTER = `${WIKI}/thumb/b/b9/Elephants_Dream_s8_proog.jpg/960px-Elephants_Dream_s8_proog.jpg`;
const ED_BACKDROP = `${WIKI}/thumb/e/e8/Elephants_Dream_s5_both.jpg/1280px-Elephants_Dream_s5_both.jpg`;
const ED_MACHINE = `${WIKI}/0/0c/Elephants_Dream_Machine.jpg`;
const SINTEL_POSTER = `${WIKI}/thumb/8/8f/Sintel_poster.jpg/500px-Sintel_poster.jpg`;
const SINTEL_BACKDROP = `${WIKI}/thumb/2/20/Character_Sintel-clothes-1b.png/1280px-Character_Sintel-clothes-1b.png`;
const TOS_POSTER = `${WIKI}/thumb/7/70/Tos-poster.png/500px-Tos-poster.png`;

const DEMO = "Catálogo de demostración";

function movie(c: Omit<Content, "kind" | "episodes" | "category" | "source"> & { category?: string }): Content {
  return { kind: "MOVIE", episodes: [], category: c.category ?? c.genres[0], source: DEMO, ...c };
}

const bigBuckBunny = movie({
  id: "bbb",
  title: "Big Buck Bunny",
  description:
    "Un conejo gigante y bonachón decide darles una lección a tres roedores abusivos que no paran de arruinarle el día en el bosque. El clásico cortometraje abierto del Blender Institute.",
  year: 2008,
  genres: ["Animación", "Comedia"],
  durationMin: 10,
  rating: "TP",
  posterUrl: BBB_POSTER,
  backdropUrl: BBB_BACKDROP,
  streamUrl: BBB_STREAM,
  accent: "#30D158",
  featured: true,
});

const elephantsDream = movie({
  id: "elephants-dream",
  title: "Elephants Dream",
  description:
    "Emo y Proog recorren una máquina infinita y laberíntica que parece tener voluntad propia. La primera película abierta de la historia, creada íntegramente con software libre.",
  year: 2006,
  genres: ["Ciencia ficción", "Surrealismo"],
  durationMin: 11,
  rating: "+7",
  posterUrl: ED_POSTER,
  backdropUrl: ED_BACKDROP,
  streamUrl: ED_STREAM,
  accent: "#FF9F0A",
  featured: true,
});

const sintel = movie({
  id: "sintel",
  title: "Sintel",
  description:
    "Una joven guerrera atraviesa tierras hostiles en busca de Scales, el pequeño dragón al que rescató y crió. Tráiler oficial del cortometraje épico del Blender Institute.",
  year: 2010,
  genres: ["Fantasía", "Aventura"],
  durationMin: 1,
  rating: "+12",
  posterUrl: SINTEL_POSTER,
  backdropUrl: SINTEL_BACKDROP,
  streamUrl: SINTEL_STREAM,
  accent: "#FF453A",
  featured: true,
});

const tearsOfSteel = movie({
  id: "tears-of-steel",
  title: "Tears of Steel",
  description:
    "En una Ámsterdam futurista, un grupo de científicos y guerreros intenta salvar al mundo de unos robots destructivos recreando un momento clave del pasado.",
  year: 2012,
  genres: ["Ciencia ficción", "Acción"],
  durationMin: 12,
  rating: "+12",
  posterUrl: TOS_POSTER,
  backdropUrl: TOS_POSTER,
  streamUrl: TOS_STREAM,
  accent: "#64D2FF",
  featured: true,
});

const angelOne = movie({
  id: "angel-one",
  title: "Angel One",
  description: "Clip de demostración del reproductor Shaka con varias pistas de audio y calidad adaptable.",
  year: 2016,
  genres: ["Pruebas técnicas"],
  durationMin: 1,
  rating: "TP",
  streamUrl: ANGEL_STREAM,
  accent: "#BF5AF2",
});

const bipBop = movie({
  id: "bipbop",
  title: "BipBop HLS",
  description:
    "Stream de referencia de Apple en HLS con fMP4 y varias calidades. Ideal para comprobar la calidad adaptable del reproductor.",
  year: 2017,
  genres: ["Pruebas técnicas"],
  durationMin: 30,
  rating: "TP",
  streamUrl: BIPBOP_STREAM,
  accent: "#5E5CE6",
});

const ep = (id: string, number: number, title: string, description: string, durationMin: number, streamUrl: string, thumbUrl?: string): Episode => ({
  id, number, title, description, durationMin, streamUrl, thumbUrl,
});

const blenderSeries: Content = {
  id: "blender-open-movies",
  title: "Blender Open Movies",
  kind: "SERIES",
  description:
    "Antología de los cortometrajes abiertos del Blender Institute: animación, fantasía y ciencia ficción hechas con software libre y publicadas bajo Creative Commons.",
  year: 2006,
  genres: ["Animación", "Antología"],
  rating: "+7",
  posterUrl: ED_MACHINE,
  backdropUrl: BBB_FOREST,
  accent: "#FFD60A",
  featured: true,
  category: "Animación",
  source: DEMO,
  episodes: [
    ep("bom-1", 1, "Elephants Dream", elephantsDream.description, 11, ED_STREAM, ED_BACKDROP),
    ep("bom-2", 2, "Big Buck Bunny", bigBuckBunny.description, 10, BBB_STREAM, BBB_BACKDROP),
    ep("bom-3", 3, "Sintel (tráiler)", sintel.description, 1, SINTEL_STREAM, SINTEL_BACKDROP),
    ep("bom-4", 4, "Tears of Steel", tearsOfSteel.description, 12, TOS_STREAM, TOS_POSTER),
  ],
};

const streamingLab: Content = {
  id: "streaming-lab",
  title: "Laboratorio de Streaming",
  kind: "SERIES",
  description:
    "Una colección de streams de referencia de Apple, Mux y Shaka para probar HLS, calidad adaptable, varias pistas de audio y distintos contenedores.",
  year: 2024,
  genres: ["Tecnología"],
  rating: "TP",
  accent: "#5E5CE6",
  category: "Tecnología",
  source: DEMO,
  episodes: [
    ep("lab-1", 1, "Mux · Prueba HLS", "Stream HLS de prueba de Mux.", 10, MUX_TEST_STREAM),
    ep("lab-2", 2, "Apple · BipBop fMP4", bipBop.description, 30, BIPBOP_STREAM),
    ep("lab-3", 3, "Shaka · Angel One", angelOne.description, 1, ANGEL_STREAM),
    ep("lab-4", 4, "Shaka · HLS con MPEG-TS", "Stream avanzado de Apple empaquetado en MPEG-TS.", 30, SHAKA_TS_STREAM),
  ],
};

const NEWS_ES = "Noticias en español";
const NEWS_WORLD = "Noticias internacionales";

const live = (id: string, title: string, category: string, streamUrl: string, accent: string, description: string): Content => ({
  id, title, kind: "LIVE", description, genres: [category], category, streamUrl, accent, episodes: [],
  source: "Señal pública en abierto",
});

const liveChannels: Content[] = [
  live("dw-es", "DW Español", NEWS_ES, "https://dwamdstream104.akamaized.net/hls/live/2015530/dwstream104/index.m3u8", "#0A84FF",
    "Deutsche Welle en español: noticias y documentales para América Latina."),
  live("rtve-24h", "Canal 24 Horas", NEWS_ES, "https://ztnr.rtve.es/ztnr/1694255.m3u8", "#FF453A",
    "El canal de noticias continuas de Radiotelevisión Española."),
  live("aljazeera-en", "Al Jazeera English", NEWS_WORLD, "https://live-hls-apps-aje-fa.getaj.net/AJE/index.m3u8", "#FF9F0A",
    "International news and current affairs from Doha."),
  live("nhk-world", "NHK World Japan", NEWS_WORLD, "https://masterpl.hls.nhkworld.jp/hls/w/live/smarttv.m3u8", "#BF5AF2",
    "The international service of Japan's public broadcaster."),
  live("trt-world", "TRT World", NEWS_WORLD, "https://tv-trtworld.medya.trt.com.tr/master.m3u8", "#FF375F",
    "Global news from Istanbul, in English."),
  live("dw-de", "DW Deutsch", NEWS_WORLD, "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8", "#0060AA",
    "Deutsche Welle auf Deutsch."),
  live("dw-docs", "DW Internacional", NEWS_WORLD, "https://dwamdstream103.akamaized.net/hls/live/2015526/dwstream103/index.m3u8", "#004E88",
    "Deutsche Welle: documentales y actualidad internacional."),
];

export const demoCatalog: Content[] = [
  bigBuckBunny, elephantsDream, sintel, tearsOfSteel, angelOne, bipBop, blenderSeries, streamingLab, ...liveChannels,
];
