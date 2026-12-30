#!/usr/bin/env python3
"""
Builds the pre-populated read-only SQLite database `app/src/main/assets/quran/quran_content.db`
and `app/src/main/assets/quran/tafsir_manifest.json` from pinned GitHub commits.

Zero AI-generated or summarized religious text: every ayah, tafsir, and word meaning
is copied verbatim (UTF-8) from the pinned upstream JSON sources.
"""

from __future__ import annotations

import hashlib
import json
import os
import re
import sqlite3
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS_QURAN_DIR = ROOT / "app" / "src" / "main" / "assets" / "quran"
DB_PATH = ASSETS_QURAN_DIR / "quran_content.db"
MANIFEST_PATH = ASSETS_QURAN_DIR / "tafsir_manifest.json"
REPORT_PATH = ROOT / "scripts" / "build_report.json"

HANAFI_COMMIT = "101f8c59c4a40aff083f498a26a438d43fb7231a"
SPA5K_COMMIT = "3dc9adbd08e899343a55ae1883fb32dc6fa2e480"
AKG_COMMIT = "b98711e1d2839d2144ac7edfa0fc441e3dd92ea5"

HANAFI_BASE = f"https://raw.githubusercontent.com/hanafiakh/tafsir-api/{HANAFI_COMMIT}/api"
SPA5K_BASE = f"https://raw.githubusercontent.com/spa5k/tafsir_api/{SPA5K_COMMIT}/tafsir"

# Standard King Fahd Mushaf Medinan surahs (28 surahs; remaining 86 are Meccan)
MEDINAN_SURAHS = {
    2, 3, 4, 5, 8, 9, 13, 22, 24, 33, 47, 48, 49, 55,
    57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 76, 98, 99, 110,
}

# Exact mirror of com.example.core.common.ArabicNormalizer
DIACRITICS_RE = re.compile(r"[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED]")
TATWEEL_RE = re.compile(r"\u0640")
PUNCT_RE = re.compile(r"[!\"#$%&'()*+,\-./:;<=>?@\[\]^_`{|}~«»﴿﴾،؛؟ـ\"'`\u060C\u061B\u061F\u06DE\u06E9]")
MULTI_SPACE_RE = re.compile(r"\s+")


def normalize_arabic(text: str | None, unify_ta_marbuta: bool = True) -> str:
    if not text:
        return ""
    s = text.strip()
    s = DIACRITICS_RE.sub("", s)
    s = TATWEEL_RE.sub("", s)
    s = (
        s.replace("أ", "ا")
        .replace("إ", "ا")
        .replace("آ", "ا")
        .replace("ٱ", "ا")
        .replace("ؤ", "و")
        .replace("ئ", "ي")
        .replace("ى", "ي")
    )
    if unify_ta_marbuta:
        s = s.replace("ة", "ه")
    s = PUNCT_RE.sub(" ", s)
    s = MULTI_SPACE_RE.sub(" ", s)
    return s.strip().lower()


def strip_bismillah_if_embedded(surah: int, ayah: int, text: str) -> str:
    """
    Some source entries prepend Bismillah to ayah 1 of surahs 2..114 (except 9).
    Preserve original text verbatim unless clearly redundant leading Bismillah
    marker? Wait: to remain strictly verbatim we keep the source ayah text as-is,
    except trim outer whitespace.
    """
    return (text or "").strip()


def fetch_json(url: str):
    req = urllib.request.Request(url, headers={"User-Agent": "sullam-tafsir-builder/1.0"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        raw = resp.read()
    return json.loads(raw.decode("utf-8")), hashlib.sha256(raw).hexdigest(), len(raw)


def normalize_surah_map(all_data) -> dict[int, list[dict]]:
    result: dict[int, list[dict]] = {}
    if isinstance(all_data, dict):
        if "surahs" in all_data and isinstance(all_data["surahs"], list):
            for s in all_data["surahs"]:
                result[int(s["surah"])] = s.get("ayahs", [])
        else:
            for k, v in all_data.items():
                if str(k).isdigit():
                    ayahs = v.get("ayahs", []) if isinstance(v, dict) else v
                    result[int(k)] = ayahs
    return result


def clean_word_token(raw: str) -> str:
    """Strip standalone waqf/rub markers so tappable word buttons stay clean."""
    return raw.strip(" \t\n\r\u06DE\u06E9")


def is_decorative_mark(token: str) -> bool:
    """Skip standalone Quranic stop signs / rub-el-hizb symbols as standalone words."""
    stripped = DIACRITICS_RE.sub("", token).strip(" \u06DE\u06E9\u06D6\u06D7\u06D8\u06D9\u06DA\u06DB\u06DC")
    return len(stripped) == 0


def tokenize_ayah(text: str) -> list[str]:
    tokens = []
    for raw in text.split():
        tok = clean_word_token(raw)
        if tok and not is_decorative_mark(tok):
            tokens.append(tok)
    return tokens


def normalize_uthmanic_for_match(text: str | None) -> str:
    """Secondary match-only normalizer handling Uthmanic dagger alef (\u0670) and waw/ya alef variants."""
    if not text:
        return ""
    s = text.strip()
    # In Uthmani script: ٱلصَّلَوٰةِ / ٱلزَّكَوٰةِ / ٱلْحَيَوٰةَ often write وٰ or يٰ for alef
    s = s.replace("\u0648\u0670", "ا").replace("\u0649\u0670", "ا").replace("\u0670", "ا")
    # Remove small high alef/marks after normalizing dagger alef
    s = s.replace("ا\u0649", "ا")
    return normalize_arabic(s)


def match_siraaj_words_to_tokens(
    tokens: list[str],
    siraaj_words: list[dict],
    source_name: str,
) -> tuple[dict[int, tuple[str, str, str]], int, int]:
    """
    Match verbatim `siraaj` word/phrase meanings onto ayah token positions (1-indexed).
    Returns:
      - matched: {pos_1based: (meaning_verbatim, source_name, phrase_verbatim)}
      - total_siraaj_entries
      - unmatched_siraaj_entries
    Never invents meanings! Only attaches verbatim meanings from `siraaj`.
    """
    norm_tokens = [normalize_arabic(t) for t in tokens]
    u_tokens = [normalize_uthmanic_for_match(t) for t in tokens]
    matched: dict[int, tuple[str, str, str]] = {}
    used_positions: set[int] = set()
    unmatched = 0

    for entry in siraaj_words or []:
        phrase = (entry.get("word") or "").strip()
        meaning = (entry.get("meaning") or "").strip()
        if not phrase or not meaning:
            continue

        phrase_parts = [p for p in normalize_arabic(phrase).split() if p]
        u_parts = [p for p in normalize_uthmanic_for_match(phrase).split() if p]
        if not phrase_parts:
            unmatched += 1
            continue

        found_idx = None
        plen = len(phrase_parts)

        # 1) Exact consecutive token match (standard + Uthmanic match key)
        for cand_tokens, cand_parts in ((norm_tokens, phrase_parts), (u_tokens, u_parts)):
            if found_idx is not None:
                break
            for i in range(0, len(cand_tokens) - plen + 1):
                if (i + 1) in used_positions:
                    continue
                if cand_tokens[i : i + plen] == cand_parts:
                    found_idx = i
                    break

        # 2) Single-word tolerant match (strip ال / attached و،ف،ب،ل،ك / Uthmanic alef difference)
        if found_idx is None and plen == 1:
            t1 = phrase_parts[0]
            t2 = u_parts[0] if u_parts else t1
            strip_al = lambda x: x[2:] if x.startswith("ال") and len(x) > 3 else x
            strip_al_no_a = lambda x: strip_al(x).replace("ا", "")
            for i in range(len(norm_tokens)):
                if (i + 1) in used_positions:
                    continue
                nt = norm_tokens[i]
                ut = u_tokens[i]
                if not nt:
                    continue
                if (
                    ut == t2
                    or strip_al(nt) == strip_al(t1)
                    or strip_al(ut) == strip_al(t2)
                    or (len(t2) >= 3 and (ut.endswith(t2) or t2.endswith(ut)))
                ):
                    found_idx = i
                    break
                if len(strip_al_no_a(t2)) >= 3 and strip_al_no_a(ut) == strip_al_no_a(t2):
                    found_idx = i
                    break
                if len(t2) >= 3 and (t2 in ut or strip_al(t2) in ut) and abs(len(ut) - len(t2)) <= 2:
                    found_idx = i
                    break

        # 3) Multi-word phrase fallback: match a distinctive word inside phrase
        if found_idx is None and plen > 1:
            for cand in u_parts:
                if len(cand) < 2:
                    continue
                for i, ut in enumerate(u_tokens):
                    if (i + 1) in used_positions:
                        continue
                    if ut == cand or (len(cand) >= 3 and ut.endswith(cand)):
                        found_idx = i
                        break
                if found_idx is not None:
                    break

        if found_idx is not None:
            pos = found_idx + 1
            matched[pos] = (meaning, source_name, phrase)
            used_positions.add(pos)
        else:
            unmatched += 1

    return matched, len(siraaj_words or []), unmatched


def create_schema(conn: sqlite3.Connection) -> None:
    cur = conn.cursor()
    cur.executescript(
        """
        PRAGMA encoding = 'UTF-8';
        PRAGMA page_size = 4096;
        PRAGMA foreign_keys = OFF;

        DROP TABLE IF EXISTS ayahs_fts;
        DROP TABLE IF EXISTS tafsir_fts;
        DROP TABLE IF EXISTS words_fts;
        DROP TABLE IF EXISTS tafsir_entries;
        DROP TABLE IF EXISTS tafsir_sources;
        DROP TABLE IF EXISTS ayah_words;
        DROP TABLE IF EXISTS ayahs;
        DROP TABLE IF EXISTS surahs;
        DROP TABLE IF EXISTS db_meta;

        CREATE TABLE db_meta (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
        );

        CREATE TABLE surahs (
            id INTEGER PRIMARY KEY,
            name_ar TEXT NOT NULL,
            name_en TEXT NOT NULL,
            revelation_type TEXT NOT NULL,
            ayah_count INTEGER NOT NULL,
            bismillah_pre INTEGER NOT NULL
        );

        CREATE TABLE ayahs (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            surah INTEGER NOT NULL,
            ayah INTEGER NOT NULL,
            text_uthmani TEXT NOT NULL,
            text_plain_norm TEXT NOT NULL,
            UNIQUE(surah, ayah)
        );

        CREATE TABLE ayah_words (
            row_id INTEGER PRIMARY KEY AUTOINCREMENT,
            id TEXT NOT NULL UNIQUE,
            surah INTEGER NOT NULL,
            ayah INTEGER NOT NULL,
            word_position INTEGER NOT NULL,
            word_text TEXT NOT NULL,
            word_norm TEXT NOT NULL,
            meaning TEXT,
            meaning_source TEXT,
            meaning_phrase TEXT,
            meaning_norm TEXT,
            UNIQUE(surah, ayah, word_position)
        );
        CREATE INDEX idx_words_gharib ON ayah_words(surah, ayah, word_position) WHERE meaning IS NOT NULL;

        CREATE TABLE tafsir_sources (
            id TEXT PRIMARY KEY,
            name_ar TEXT NOT NULL,
            author_ar TEXT NOT NULL,
            is_bundled INTEGER NOT NULL,
            is_default INTEGER NOT NULL,
            repo_url TEXT NOT NULL,
            pinned_commit TEXT NOT NULL,
            license_note TEXT NOT NULL,
            approx_size_mb REAL NOT NULL,
            slug TEXT NOT NULL,
            format_type TEXT NOT NULL,
            url_template TEXT NOT NULL,
            sort_order INTEGER NOT NULL
        );

        CREATE TABLE tafsir_entries (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            source_id TEXT NOT NULL,
            surah INTEGER NOT NULL,
            ayah INTEGER NOT NULL,
            text TEXT NOT NULL,
            text_norm TEXT NOT NULL,
            UNIQUE(source_id, surah, ayah)
        );
        CREATE INDEX idx_tafsir_surah_ayah ON tafsir_entries(surah, ayah);

        -- External-content FTS4 tables (ZERO duplicate text storage, full diacritic-insensitive speed!)
        CREATE VIRTUAL TABLE ayahs_fts USING fts4(
            content="ayahs",
            text_plain_norm
        );

        CREATE VIRTUAL TABLE tafsir_fts USING fts4(
            content="tafsir_entries",
            text_norm
        );

        CREATE VIRTUAL TABLE words_fts USING fts4(
            content="ayah_words",
            word_norm,
            meaning_norm
        );
        """
    )
    conn.commit()


def build_sources_manifest() -> list[dict]:
    return [
        {
            "id": "muyassar",
            "name_ar": "التفسير الميسّر",
            "author_ar": "مجمع الملك فهد لطباعة المصحف الشريف",
            "is_bundled": True,
            "is_default": True,
            "repo_url": "https://github.com/hanafiakh/tafsir-api",
            "pinned_commit": HANAFI_COMMIT,
            "license_note": "مصدر البيانات: Quranpedia (إصدار 2026-12-25) عبر hanafiakh/tafsir-api — راجع REPORT.md لتفاصيل حقوق النشر.",
            "approx_size_mb": 4.0,
            "slug": "muyassar",
            "format_type": "hanafi_surah",
            "url_template": f"{HANAFI_BASE}/muyassar/{{surah}}.json",
            "sort_order": 1,
        },
        {
            "id": "mukhtasar",
            "name_ar": "المختصر في التفسير",
            "author_ar": "مركز تفسير للدراسات القرآنية",
            "is_bundled": True,
            "is_default": False,
            "repo_url": "https://github.com/hanafiakh/tafsir-api",
            "pinned_commit": HANAFI_COMMIT,
            "license_note": "مصدر معاصر محفوظ الحقوق لناشره (مركز تفسير) عبر Quranpedia — يتطلب إذنًا قبل النشر التجاري أو إعادة التوزيع.",
            "approx_size_mb": 3.5,
            "slug": "mukhtasar",
            "format_type": "hanafi_surah",
            "url_template": f"{HANAFI_BASE}/mukhtasar/{{surah}}.json",
            "sort_order": 2,
        },
        {
            "id": "siraaj",
            "name_ar": "السراج في غريب القرآن",
            "author_ar": "د. محمد بن عبد العزيز الخضيري",
            "is_bundled": True,
            "is_default": False,
            "repo_url": "https://github.com/hanafiakh/tafsir-api",
            "pinned_commit": HANAFI_COMMIT,
            "license_note": "مصدر معاصر محفوظ الحقوق لمؤلفه وناشره عبر Quranpedia — يتطلب إذنًا قبل النشر العام.",
            "approx_size_mb": 2.9,
            "slug": "siraaj",
            "format_type": "hanafi_surah",
            "url_template": f"{HANAFI_BASE}/siraaj/{{surah}}.json",
            "sort_order": 3,
        },
        {
            "id": "saadi",
            "name_ar": "تفسير السعدي",
            "author_ar": "عبد الرحمن بن ناصر السعدي",
            "is_bundled": False,
            "is_default": False,
            "repo_url": "https://github.com/hanafiakh/tafsir-api",
            "pinned_commit": HANAFI_COMMIT,
            "license_note": "مصدر البيانات: Quranpedia (إصدار 2026-12-25) عبر hanafiakh/tafsir-api.",
            "approx_size_mb": 6.8,
            "slug": "saadi",
            "format_type": "hanafi_surah",
            "url_template": f"{HANAFI_BASE}/saadi/{{surah}}.json",
            "sort_order": 4,
        },
        {
            "id": "ibn-kathir",
            "name_ar": "تفسير ابن كثير",
            "author_ar": "الحافظ عماد الدين بن كثير",
            "is_bundled": False,
            "is_default": False,
            "repo_url": "https://github.com/spa5k/tafsir_api",
            "pinned_commit": SPA5K_COMMIT,
            "license_note": "رخصة المستودع: MIT (spa5k/tafsir_api) — نص تراثي.",
            "approx_size_mb": 24.0,
            "slug": "ar-tafsir-ibn-kathir",
            "format_type": "spa5k_surah",
            "url_template": f"{SPA5K_BASE}/ar-tafsir-ibn-kathir/{{surah}}.json",
            "sort_order": 5,
        },
        {
            "id": "tabari",
            "name_ar": "تفسير الطبري",
            "author_ar": "الإمام أبو جعفر محمد بن جرير الطبري",
            "is_bundled": False,
            "is_default": False,
            "repo_url": "https://github.com/spa5k/tafsir_api",
            "pinned_commit": SPA5K_COMMIT,
            "license_note": "رخصة المستودع: MIT (spa5k/tafsir_api) — نص تراثي.",
            "approx_size_mb": 42.0,
            "slug": "ar-tafsir-al-tabari",
            "format_type": "spa5k_surah",
            "url_template": f"{SPA5K_BASE}/ar-tafsir-al-tabari/{{surah}}.json",
            "sort_order": 6,
        },
        {
            "id": "baghawi",
            "name_ar": "تفسير البغوي",
            "author_ar": "الإمام أبو محمد الحسين بن مسعود البغوي",
            "is_bundled": False,
            "is_default": False,
            "repo_url": "https://github.com/spa5k/tafsir_api",
            "pinned_commit": SPA5K_COMMIT,
            "license_note": "رخصة المستودع: MIT (spa5k/tafsir_api) — نص تراثي.",
            "approx_size_mb": 19.0,
            "slug": "ar-tafsir-al-baghawi",
            "format_type": "spa5k_surah",
            "url_template": f"{SPA5K_BASE}/ar-tafsir-al-baghawi/{{surah}}.json",
            "sort_order": 7,
        },
        {
            "id": "asbab-nuzul",
            "name_ar": "أسباب النزول",
            "author_ar": "أبو الحسن علي بن أحمد الواحدي",
            "is_bundled": False,
            "is_default": False,
            "repo_url": "https://github.com/spa5k/tafsir_api",
            "pinned_commit": SPA5K_COMMIT,
            "license_note": "رخصة المستودع: MIT (spa5k/tafsir_api) — نص تراثي.",
            "approx_size_mb": 3.2,
            "slug": "ar-asbab-al-nuzul-al-wahidi",
            "format_type": "spa5k_surah",
            "url_template": f"{SPA5K_BASE}/ar-asbab-al-nuzul-al-wahidi/{{surah}}.json",
            "sort_order": 8,
        },
        {
            "id": "jalalayn",
            "name_ar": "تفسير الجلالين",
            "author_ar": "جلال الدين المحلي وجلال الدين السيوطي",
            "is_bundled": False,
            "is_default": False,
            "repo_url": "https://github.com/hanafiakh/tafsir-api",
            "pinned_commit": HANAFI_COMMIT,
            "license_note": "مصدر البيانات: Quranpedia (إصدار 2026-12-25) — نص تراثي.",
            "approx_size_mb": 3.6,
            "slug": "jalalayn",
            "format_type": "hanafi_surah",
            "url_template": f"{HANAFI_BASE}/jalalayn/{{surah}}.json",
            "sort_order": 9,
        },
    ]


def main() -> int:
    ASSETS_QURAN_DIR.mkdir(parents=True, exist_ok=True)
    if DB_PATH.exists():
        DB_PATH.unlink()

    print("Downloading surahs metadata and bundled tafsirs from pinned commit:", HANAFI_COMMIT)
    surahs_meta_json, surahs_sha, _ = fetch_json(f"{HANAFI_BASE}/muyassar/surahs.json")
    muyassar_raw, muyassar_sha, muyassar_bytes = fetch_json(f"{HANAFI_BASE}/muyassar/all.json")
    mukhtasar_raw, mukhtasar_sha, mukhtasar_bytes = fetch_json(f"{HANAFI_BASE}/mukhtasar/all.json")
    siraaj_raw, siraaj_sha, siraaj_bytes = fetch_json(f"{HANAFI_BASE}/siraaj/all.json")

    muyassar_map = normalize_surah_map(muyassar_raw)
    mukhtasar_map = normalize_surah_map(mukhtasar_raw)
    siraaj_map = normalize_surah_map(siraaj_raw)

    surah_list = surahs_meta_json.get("surahs", [])
    print(f"Loaded {len(surah_list)} surahs metadata.")

    conn = sqlite3.connect(str(DB_PATH))
    create_schema(conn)
    cur = conn.cursor()

    sources = build_sources_manifest()
    for src in sources:
        cur.execute(
            """
            INSERT INTO tafsir_sources(
                id, name_ar, author_ar, is_bundled, is_default,
                repo_url, pinned_commit, license_note, approx_size_mb,
                slug, format_type, url_template, sort_order
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (
                src["id"], src["name_ar"], src["author_ar"],
                1 if src["is_bundled"] else 0,
                1 if src["is_default"] else 0,
                src["repo_url"], src["pinned_commit"], src["license_note"],
                src["approx_size_mb"], src["slug"], src["format_type"],
                src["url_template"], src["sort_order"],
            ),
        )

    total_ayahs = 0
    total_words = 0
    words_with_meaning = 0
    siraaj_total_entries = 0
    siraaj_unmatched_entries = 0
    missing_muyassar = []
    missing_mukhtasar = []
    siraaj_empty_ayahs = 0
    siraaj_name = "السراج في بيان غريب القرآن"

    for s_info in surah_list:
        s_num = int(s_info["surah"])
        s_name = (s_info.get("name") or "").strip()
        rev_type = "مدنية" if s_num in MEDINAN_SURAHS else "مكية"
        bismillah_pre = 0 if s_num in (1, 9) else 1

        muy_ayahs = {int(a["ayah"]): a for a in muyassar_map.get(s_num, [])}
        muk_ayahs = {int(a["ayah"]): a for a in mukhtasar_map.get(s_num, [])}
        sir_ayahs = {int(a["ayah"]): a for a in siraaj_map.get(s_num, [])}

        expected_count = int(s_info.get("ayahs") or len(muy_ayahs))
        cur.execute(
            """
            INSERT INTO surahs(id, name_ar, name_en, revelation_type, ayah_count, bismillah_pre)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
            (s_num, s_name, f"Surah {s_num}", rev_type, expected_count, bismillah_pre),
        )

        for a_num in range(1, expected_count + 1):
            m_obj = muy_ayahs.get(a_num)
            k_obj = muk_ayahs.get(a_num)
            sr_obj = sir_ayahs.get(a_num)

            ayah_text = ""
            for obj in (m_obj, k_obj, sr_obj):
                if obj and (obj.get("text") or "").strip():
                    ayah_text = strip_bismillah_if_embedded(s_num, a_num, obj["text"])
                    break

            if not ayah_text:
                print(f"WARNING: Missing ayah text for {s_num}:{a_num}", file=sys.stderr)
                continue

            text_norm = normalize_arabic(ayah_text)
            cur.execute(
                """
                INSERT INTO ayahs(surah, ayah, text_uthmani, text_plain_norm)
                VALUES (?, ?, ?, ?)
                """,
                (s_num, a_num, ayah_text, text_norm),
            )
            total_ayahs += 1

            # Tokenize ayah words & match verbatim siraaj meanings
            tokens = tokenize_ayah(ayah_text)
            sr_words = sr_obj.get("words", []) if sr_obj else []
            matched, entry_count, unmatched_count = match_siraaj_words_to_tokens(tokens, sr_words, siraaj_name)
            siraaj_total_entries += entry_count
            siraaj_unmatched_entries += unmatched_count

            for pos, tok in enumerate(tokens, start=1):
                word_id = f"{s_num}:{a_num}:{pos}"
                w_norm = normalize_arabic(tok)
                match = matched.get(pos)
                if match:
                    meaning_text, meaning_src, phrase_text = match
                    meaning_norm = normalize_arabic(meaning_text)
                    words_with_meaning += 1
                else:
                    meaning_text = None
                    meaning_src = None
                    phrase_text = None
                    meaning_norm = ""

                cur.execute(
                    """
                    INSERT INTO ayah_words(
                        id, surah, ayah, word_position, word_text, word_norm,
                        meaning, meaning_source, meaning_phrase, meaning_norm
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        word_id, s_num, a_num, pos, tok, w_norm,
                        meaning_text, meaning_src, phrase_text, meaning_norm,
                    ),
                )
                total_words += 1

            # Tafsir entries: muyassar
            m_taf = (m_obj.get("tafsir") or "").strip() if m_obj else ""
            if m_taf:
                mt_norm = normalize_arabic(m_taf)
                cur.execute(
                    "INSERT INTO tafsir_entries(source_id, surah, ayah, text, text_norm) VALUES (?, ?, ?, ?, ?)",
                    ("muyassar", s_num, a_num, m_taf, mt_norm),
                )
            else:
                missing_muyassar.append(f"{s_num}:{a_num}")

            # Tafsir entries: mukhtasar
            k_taf = (k_obj.get("tafsir") or "").strip() if k_obj else ""
            if k_taf:
                kt_norm = normalize_arabic(k_taf)
                cur.execute(
                    "INSERT INTO tafsir_entries(source_id, surah, ayah, text, text_norm) VALUES (?, ?, ?, ?, ?)",
                    ("mukhtasar", s_num, a_num, k_taf, kt_norm),
                )
            else:
                missing_mukhtasar.append(f"{s_num}:{a_num}")

            # Tafsir entries: siraaj (raw ayah notes — only where non-empty)
            sr_taf = (sr_obj.get("tafsir") or "").strip() if sr_obj else ""
            if sr_taf:
                st_norm = normalize_arabic(sr_taf)
                cur.execute(
                    "INSERT INTO tafsir_entries(source_id, surah, ayah, text, text_norm) VALUES (?, ?, ?, ?, ?)",
                    ("siraaj", s_num, a_num, sr_taf, st_norm),
                )
            else:
                siraaj_empty_ayahs += 1

    # Rebuild external-content FTS4 indexes in one fast pass (zero duplicate text!)
    cur.execute("INSERT INTO ayahs_fts(ayahs_fts) VALUES('rebuild')")
    cur.execute("INSERT INTO tafsir_fts(tafsir_fts) VALUES('rebuild')")
    cur.execute("INSERT INTO words_fts(words_fts) VALUES('rebuild')")
    cur.execute("INSERT INTO ayahs_fts(ayahs_fts) VALUES('optimize')")
    cur.execute("INSERT INTO tafsir_fts(tafsir_fts) VALUES('optimize')")
    cur.execute("INSERT INTO words_fts(words_fts) VALUES('optimize')")

    meta_pairs = [
        ("schema_version", "1"),
        ("hanafi_commit", HANAFI_COMMIT),
        ("spa5k_commit", SPA5K_COMMIT),
        ("akg_commit_reference_only", AKG_COMMIT),
        ("surah_count", str(len(surah_list))),
        ("ayah_count", str(total_ayahs)),
        ("word_count", str(total_words)),
        ("gharib_words_count", str(words_with_meaning)),
        ("muyassar_sha256", muyassar_sha),
        ("mukhtasar_sha256", mukhtasar_sha),
        ("siraaj_sha256", siraaj_sha),
    ]
    cur.executemany("INSERT INTO db_meta(key, value) VALUES (?, ?)", meta_pairs)

    conn.commit()
    cur.execute("VACUUM")
    conn.close()

    db_size = DB_PATH.stat().st_size
    db_sha256 = hashlib.sha256(DB_PATH.read_bytes()).hexdigest()

    manifest = {
        "schema_version": 1,
        "bundled_db_sha256": db_sha256,
        "bundled_db_size_bytes": db_size,
        "sources": sources,
    }
    MANIFEST_PATH.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")

    report = {
        "surahs_count": len(surah_list),
        "ayahs_count": total_ayahs,
        "words_total": total_words,
        "words_with_siraaj_meaning": words_with_meaning,
        "siraaj_total_entries": siraaj_total_entries,
        "siraaj_unmatched_entries": siraaj_unmatched_entries,
        "siraaj_empty_ayahs": siraaj_empty_ayahs,
        "missing_muyassar_count": len(missing_muyassar),
        "missing_muyassar_sample": missing_muyassar[:20],
        "missing_mukhtasar_count": len(missing_mukhtasar),
        "missing_mukhtasar_sample": missing_mukhtasar[:20],
        "db_size_bytes": db_size,
        "db_size_mb": round(db_size / (1024 * 1024), 2),
        "db_sha256": db_sha256,
        "commits": {
            "hanafiakh/tafsir-api": HANAFI_COMMIT,
            "spa5k/tafsir_api": SPA5K_COMMIT,
            "akg418/quraan": AKG_COMMIT,
        },
        "source_bytes": {
            "muyassar": muyassar_bytes,
            "mukhtasar": mukhtasar_bytes,
            "siraaj": siraaj_bytes,
        },
    }
    REPORT_PATH.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")

    print(json.dumps(report, ensure_ascii=False, indent=2))
    assert len(surah_list) == 114, f"Expected 114 surahs, got {len(surah_list)}"
    assert total_ayahs == 6236, f"Expected 6236 ayahs, got {total_ayahs}"
    print("SUCCESS: Verified 114 surahs and 6236 ayahs!")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
