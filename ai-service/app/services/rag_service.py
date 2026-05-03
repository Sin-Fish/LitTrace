from __future__ import annotations

from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

from ..models import RagChunk, RagEvidence
from .text_utils import normalize_whitespace, safe_excerpt, select_relevant_sentences


def run_rag(question: str, scope: str, chunks: list[RagChunk]) -> dict:
    if not chunks:
        return {
            "answer": "当前检索范围内没有可用证据，因此无法生成有依据的回答。",
            "evidences": [],
        }

    corpus = [question] + [
        normalize_whitespace(f"{chunk.paper_title} {chunk.section_title or ''} {chunk.chunk_text}")
        for chunk in chunks
    ]
    vectorizer = TfidfVectorizer(analyzer="char_wb", ngram_range=(2, 4), min_df=1)
    tfidf_matrix = vectorizer.fit_transform(corpus)
    scores = cosine_similarity(tfidf_matrix[0:1], tfidf_matrix[1:]).flatten()

    ranked_pairs = sorted(zip(chunks, scores), key=lambda pair: pair[1], reverse=True)
    evidences: list[RagEvidence] = []
    for chunk, score in ranked_pairs[:6]:
        if score <= 0:
            continue
        evidences.append(
            RagEvidence(
                paper_id=chunk.paper_id,
                paper_title=chunk.paper_title,
                section_title=chunk.section_title,
                page_no=chunk.page_no,
                excerpt=safe_excerpt(chunk.chunk_text),
                score=round(float(score), 4),
            )
        )

    answer = build_answer(question, scope, ranked_pairs)
    return {
        "answer": answer,
        "evidences": evidences,
    }


def build_answer(question: str, scope: str, ranked_pairs: list[tuple[RagChunk, float]]) -> str:
    strong_pairs = [(chunk, score) for chunk, score in ranked_pairs[:4] if score > 0.03]
    if not strong_pairs:
        return f"在 {scope} 范围内没有检索到与问题直接相关的稳定证据，建议缩小问题范围或等待更多论文完成解析。"

    evidence_lines: list[str] = []
    synthesis_fragments: list[str] = []
    for index, (chunk, score) in enumerate(strong_pairs, start=1):
        key_sentences = select_relevant_sentences(chunk.chunk_text, question, limit=1)
        core_sentence = key_sentences[0] if key_sentences else safe_excerpt(chunk.chunk_text, 120)
        location = f"《{chunk.paper_title}》"
        if chunk.section_title:
            location += f" 的“{chunk.section_title}”"
        if chunk.page_no:
            location += f"（第 {chunk.page_no} 页）"
        evidence_lines.append(f"{index}. {location} 提到：{core_sentence}")
        synthesis_fragments.append(core_sentence)

    synthesis = " ".join(dict.fromkeys(synthesis_fragments))
    return "基于当前检索到的证据，可以先得到以下结论：\n" + "\n".join(evidence_lines) + f"\n综合来看：{synthesis}"
