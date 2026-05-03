from __future__ import annotations

import re
import sys
from pathlib import Path

from .summarizer import build_summary
from .text_utils import normalize_whitespace


def parse_pdf_document(file_path: str) -> dict:
    pdf_path = Path(file_path)
    if not pdf_path.exists():
        raise FileNotFoundError(f"找不到 PDF 文件：{file_path}")

    _ensure_pypdf_available()
    from pypdf import PdfReader

    reader = PdfReader(str(pdf_path))
    page_texts: list[str] = []
    for page in reader.pages:
        page_texts.append(normalize_whitespace(page.extract_text() or ""))

    first_page_text = page_texts[0] if page_texts else ""
    full_text = "\n".join(page_texts)
    abstract_text = extract_abstract("\n".join(page_texts[:2]))
    introduction_text = extract_introduction("\n".join(page_texts[:3]))
    title = extract_title(first_page_text, pdf_path)
    authors = extract_authors(first_page_text, title)
    publication_year = extract_year(first_page_text) or extract_year(full_text)
    references = extract_references(full_text)
    chunks = build_chunks(page_texts)
    summary = build_summary(title, abstract_text, introduction_text)

    return {
        "title": title,
        "authors": authors,
        "publication_year": publication_year,
        "venue": extract_venue(first_page_text, authors),
        "abstract_text": abstract_text or None,
        "references": references,
        "chunks": chunks,
        **summary,
    }


def _ensure_pypdf_available() -> None:
    try:
        __import__("pypdf")
    except ModuleNotFoundError:
        bundled_site_packages = Path(
            r"C:\Users\linli\.cache\codex-runtimes\codex-primary-runtime\dependencies\python\Lib\site-packages"
        )
        if bundled_site_packages.exists():
            sys.path.append(str(bundled_site_packages))
        __import__("pypdf")


def extract_title(first_page_text: str, pdf_path: Path) -> str:
    candidate_lines = [
        line.strip()
        for line in re.split(r"[\r\n]+", first_page_text)
        if line.strip() and len(line.strip()) <= 220
    ]
    for line in candidate_lines[:20]:
        lowered_line = line.lower()
        if any(word in lowered_line for word in ("abstract", "摘要", "introduction", "keywords", "reference")):
            continue
        if re.search(r"@\w+|\bdoi\b|http", lowered_line):
            continue
        if 8 <= len(line) <= 180:
            return line
    return pdf_path.stem.replace("_", " ")


def extract_authors(first_page_text: str, title: str) -> list[str]:
    lines = [line.strip() for line in re.split(r"[\r\n]+", first_page_text) if line.strip()]
    try:
        title_index = lines.index(title)
    except ValueError:
        title_index = 0

    author_lines: list[str] = []
    for line in lines[title_index + 1 : title_index + 6]:
        lowered_line = line.lower()
        if any(word in lowered_line for word in ("abstract", "摘要", "introduction", "关键词", "keywords")):
            break
        if "@" in line:
            continue
        if len(line) <= 160:
            author_lines.append(line)

    authors_text = normalize_whitespace(" ".join(author_lines))
    authors = [
        author.strip()
        for author in re.split(r",| and |;|，|、", authors_text)
        if author.strip() and len(author.strip()) <= 80
    ]
    return authors[:8]


def extract_year(text: str) -> int | None:
    year_candidates = re.findall(r"\b(19\d{2}|20\d{2})\b", text)
    for year_text in year_candidates:
        year_value = int(year_text)
        if 1990 <= year_value <= 2035:
            return year_value
    return None


def extract_venue(first_page_text: str, authors: list[str]) -> str | None:
    candidate_lines = [line.strip() for line in re.split(r"[\r\n]+", first_page_text) if line.strip()]
    author_set = set(authors)
    for line in candidate_lines:
        lowered_line = line.lower()
        if line in author_set:
            continue
        if any(keyword in lowered_line for keyword in ("conference", "journal", "proceedings", "ieee", "acm", "symposium", "workshop")):
            return line
    return None


def extract_abstract(text: str) -> str:
    match = re.search(
        r"(?:^|\n)\s*(abstract|摘要)\s*[:：]?\s*(.+?)(?=\n\s*(keywords|关键词|introduction|1\.|i\.|背景|引言)\b)",
        text,
        flags=re.IGNORECASE | re.DOTALL,
    )
    if not match:
        return ""
    return normalize_whitespace(match.group(2))


def extract_introduction(text: str) -> str:
    match = re.search(
        r"(?:^|\n)\s*(introduction|引言)\s*[:：]?\s*(.+?)(?=\n\s*(2\.|ii\.|related work|相关工作|method|方法)\b)",
        text,
        flags=re.IGNORECASE | re.DOTALL,
    )
    if not match:
        return ""
    return normalize_whitespace(match.group(2))


def extract_references(full_text: str) -> list[dict]:
    match = re.search(r"(?:\n|^)\s*(references|参考文献)\s*[:：]?\s*(.+)$", full_text, flags=re.IGNORECASE | re.DOTALL)
    if not match:
        return []

    reference_block = match.group(2)
    lines = [line.strip() for line in reference_block.splitlines() if line.strip()]
    entries: list[str] = []
    buffer: list[str] = []

    for line in lines:
        is_new_entry = bool(re.match(r"^(\[?\d+\]?[\.\)]?|•)\s+", line)) or (
            buffer and len(" ".join(buffer)) > 160 and re.search(r"\b(19\d{2}|20\d{2})\b", " ".join(buffer))
        )
        if is_new_entry and buffer:
            entries.append(normalize_whitespace(" ".join(buffer)))
            buffer = [line]
        else:
            buffer.append(line)
    if buffer:
        entries.append(normalize_whitespace(" ".join(buffer)))

    parsed_entries = [parse_reference(entry) for entry in entries[:50] if entry]
    return parsed_entries


def parse_reference(raw_reference: str) -> dict:
    year_match = re.search(r"\b(19\d{2}|20\d{2})\b", raw_reference)
    ref_year = int(year_match.group(1)) if year_match else None

    title_match = re.search(r"[“\"](.+?)[”\"]", raw_reference)
    if title_match:
        ref_title = title_match.group(1).strip()
        ref_authors = raw_reference.split(title_match.group(0))[0].strip(" .")
    else:
        segments = [segment.strip() for segment in re.split(r"\.\s+", raw_reference) if segment.strip()]
        ref_authors = segments[0] if segments else ""
        title_candidates = [segment for segment in segments[1:4] if 6 <= len(segment) <= 220]
        ref_title = max(title_candidates, key=len) if title_candidates else ""

    return {
        "raw_reference": raw_reference,
        "ref_title": ref_title or None,
        "ref_authors": ref_authors or None,
        "ref_year": ref_year,
    }


def build_chunks(page_texts: list[str]) -> list[dict]:
    chunks: list[dict] = []
    chunk_index = 0

    for page_number, page_text in enumerate(page_texts, start=1):
        paragraphs = [paragraph.strip() for paragraph in re.split(r"\n{2,}|(?<=\.)\s{2,}", page_text) if paragraph.strip()]
        section_title = "正文"
        current_buffer: list[str] = []

        for paragraph in paragraphs:
            if _looks_like_heading(paragraph):
                if current_buffer:
                    chunks.append(_build_chunk(section_title, page_number, current_buffer, chunk_index))
                    chunk_index += 1
                    current_buffer = []
                section_title = paragraph
                continue

            current_buffer.append(paragraph)
            if len(" ".join(current_buffer)) >= 900:
                chunks.append(_build_chunk(section_title, page_number, current_buffer, chunk_index))
                chunk_index += 1
                current_buffer = []

        if current_buffer:
            chunks.append(_build_chunk(section_title, page_number, current_buffer, chunk_index))
            chunk_index += 1

    return chunks


def _build_chunk(section_title: str, page_number: int, paragraphs: list[str], chunk_index: int) -> dict:
    chunk_text = normalize_whitespace(" ".join(paragraphs))
    return {
        "section_title": section_title or "正文",
        "page_no": page_number,
        "chunk_text": chunk_text,
        "embedding_id": f"chunk-{page_number}-{chunk_index}",
    }


def _looks_like_heading(paragraph: str) -> bool:
    normalized_paragraph = normalize_whitespace(paragraph)
    if not normalized_paragraph:
        return False
    if len(normalized_paragraph) > 80:
        return False
    if re.match(r"^(\d+(\.\d+){0,2}|[IVX]+)\s+[A-Z\u4e00-\u9fff]", normalized_paragraph):
        return True
    return normalized_paragraph.isupper() and len(normalized_paragraph.split()) <= 10
