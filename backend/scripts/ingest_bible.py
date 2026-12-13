"""연세대 보이스성경 정적 JSON -> bible-api 모듈 resources 로 변환.

원본:  https://bc.yonsei.or.kr/ybible-v/data/chapters/{bookId:02d}_{chap:03d}.json
출력:  bible-api/src/main/resources/bible/{bookId:02d}.json  (권 단위 1파일)
       bible-api/src/main/resources/bible/books.json         (목차)

오디오 싱크 필드(start/duration/audio_file)는 낭독 기능을 쓰지 않으므로 버린다.
"""
import json
import pathlib
import sys
import time
import urllib.error
import urllib.request

BASE = "https://bc.yonsei.or.kr/ybible-v"
HERE = pathlib.Path(__file__).parent
CACHE = HERE / "cache"
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else HERE / "bible-out"

# 구약 39권 / 신약 27권
OLD_TESTAMENT_BOOKS = 39


def get_json(url: str, retries: int = 3):
    for attempt in range(retries):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"})
            with urllib.request.urlopen(req, timeout=30) as resp:
                return json.loads(resp.read().decode("utf-8"))
        except (urllib.error.URLError, TimeoutError) as exc:
            if attempt == retries - 1:
                raise
            print(f"  retry {attempt + 1}: {url} ({exc})", flush=True)
            time.sleep(2 * (attempt + 1))


def load_chapter(book_id: int, chap_no: int):
    """캐시 우선. 없으면 받아서 캐시에 저장(중단 후 이어받기 가능)."""
    cached = CACHE / f"{book_id:02d}_{chap_no:03d}.json"
    if cached.exists():
        return json.loads(cached.read_text(encoding="utf-8"))
    data = get_json(f"{BASE}/data/chapters/{book_id:02d}_{chap_no:03d}.json")
    cached.write_text(json.dumps(data, ensure_ascii=False), encoding="utf-8")
    time.sleep(0.25)
    return data


def main():
    CACHE.mkdir(parents=True, exist_ok=True)
    OUT.mkdir(parents=True, exist_ok=True)

    structure = get_json(f"{BASE}/data/bible_structure.json")
    index = []

    for book in structure["books"]:
        book_id = book["book_id"]
        chapters = []
        for chap_no in book["chapters"]:
            raw = load_chapter(book_id, chap_no)
            verses = [
                {"n": v["verse_no"], "t": v["text"].strip()}
                for v in raw["verses"]
                if v.get("text", "").strip()
            ]
            chapters.append({"n": chap_no, "verses": verses})

        testament = "OLD" if book_id <= OLD_TESTAMENT_BOOKS else "NEW"
        payload = {
            "id": book_id,
            "name": book["book_name"],
            "abbr": book["book_abbr"],
            "testament": testament,
            "chapters": chapters,
        }
        (OUT / f"{book_id:02d}.json").write_text(
            json.dumps(payload, ensure_ascii=False, separators=(",", ":")),
            encoding="utf-8",
        )

        verse_count = sum(len(c["verses"]) for c in chapters)
        index.append(
            {
                "id": book_id,
                "name": book["book_name"],
                "abbr": book["book_abbr"],
                "testament": testament,
                "chapterCount": len(chapters),
                "verseCount": verse_count,
            }
        )
        print(f"{book_id:02d} {book['book_name']}: {len(chapters)}장 {verse_count}절", flush=True)

    (OUT / "books.json").write_text(
        json.dumps({"books": index}, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )
    total_chapters = sum(b["chapterCount"] for b in index)
    total_verses = sum(b["verseCount"] for b in index)
    print(f"\n완료: {len(index)}권 {total_chapters}장 {total_verses}절 -> {OUT}")


if __name__ == "__main__":
    main()
