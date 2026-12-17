// Cifrado de lo que se guarda en el navegador: AES-256-GCM con WebCrypto.
// La clave se crea con extractable:false y vive en IndexedDB: el navegador la usa pero ningún script puede leer sus bytes.
// En localStorage queda solo el texto cifrado.
//
// Límite: protege los datos en disco (copias del perfil, otras apps, quien abra el almacenamiento).
// No protege frente a un script malicioso que corra dentro de esta misma página, porque ese script puede pedirle
// al navegador que descifre. Por eso la app no carga código de terceros.

const DB = "yontv-keys";
const STORE = "keys";
const KEY_ID = "storage";
const PREFIX = "enc1:";

/** WebCrypto e IndexedDB solo existen en contextos seguros (HTTPS o localhost). */
export const canEncrypt = (): boolean =>
  typeof crypto !== "undefined" && !!crypto.subtle && typeof indexedDB !== "undefined" && window.isSecureContext;

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const req = indexedDB.open(DB, 1);
    req.onupgradeneeded = () => req.result.createObjectStore(STORE);
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

function request<T>(db: IDBDatabase, mode: IDBTransactionMode, run: (s: IDBObjectStore) => IDBRequest<T>): Promise<T> {
  return new Promise((resolve, reject) => {
    const req = run(db.transaction(STORE, mode).objectStore(STORE));
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error);
  });
}

let keyPromise: Promise<CryptoKey> | null = null;

function getKey(): Promise<CryptoKey> {
  keyPromise ??= (async () => {
    const db = await openDb();
    const existing = await request<CryptoKey | undefined>(db, "readonly", (s) => s.get(KEY_ID));
    if (existing) return existing;
    const key = await crypto.subtle.generateKey({ name: "AES-GCM", length: 256 }, false, ["encrypt", "decrypt"]);
    await request(db, "readwrite", (s) => s.put(key, KEY_ID));
    return key;
  })().catch((e) => {
    keyPromise = null; // permite reintentar
    throw e;
  });
  return keyPromise;
}

const toBase64 = (b: Uint8Array) => btoa(String.fromCharCode(...b));
const fromBase64 = (s: string) => Uint8Array.from(atob(s), (c) => c.charCodeAt(0));

export async function encryptText(plain: string): Promise<string> {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const data = new Uint8Array(await crypto.subtle.encrypt({ name: "AES-GCM", iv }, await getKey(), new TextEncoder().encode(plain)));
  const out = new Uint8Array(iv.length + data.length);
  out.set(iv);
  out.set(data, iv.length);
  return PREFIX + toBase64(out);
}

/** Devuelve null si el dato está dañado o la clave ya no existe. */
export async function decryptText(token: string): Promise<string | null> {
  if (!token.startsWith(PREFIX)) return null;
  try {
    const bytes = fromBase64(token.slice(PREFIX.length));
    const plain = await crypto.subtle.decrypt({ name: "AES-GCM", iv: bytes.slice(0, 12) }, await getKey(), bytes.slice(12));
    return new TextDecoder().decode(plain);
  } catch {
    return null;
  }
}
