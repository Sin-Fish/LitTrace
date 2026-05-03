from __future__ import annotations

from .text_utils import extract_keywords, normalize_whitespace, split_sentences


def build_summary(title: str | None, abstract_text: str | None, introduction_text: str | None) -> dict[str, str | list[str]]:
    summary_source = normalize_whitespace(abstract_text) or normalize_whitespace(introduction_text)
    sentences = split_sentences(summary_source)

    overview_sentence = sentences[0] if sentences else f"当前论文《{title or '未命名论文'}》已完成基础解析，但尚未提炼出足够完整的正文摘要。"
    method_sentence = _pick_sentence(
        sentences,
        ["propose", "method", "approach", "framework", "model", "algorithm", "提出", "方法", "框架", "模型", "算法"],
        fallback_index=1,
    )
    conclusion_sentence = _pick_sentence(
        sentences,
        ["result", "conclusion", "show", "demonstrate", "achieve", "结果", "结论", "表明", "实验", "性能"],
        fallback_index=-1,
    )
    problem_sentence = _pick_sentence(
        sentences,
        ["problem", "challenge", "task", "address", "question", "问题", "挑战", "目标", "任务"],
        fallback_index=0,
    )

    summary_problem = _wrap_reading_note("研究问题", problem_sentence or overview_sentence)
    summary_method = _wrap_reading_note("核心方法", method_sentence or overview_sentence)
    summary_conclusion = _wrap_reading_note("主要结论", conclusion_sentence or overview_sentence)
    summary_value = _build_reading_value(title, overview_sentence, method_sentence)

    ai_summary = "；".join([
        _wrap_reading_note("一句话概括", overview_sentence),
        summary_problem,
        summary_method,
        summary_conclusion,
        summary_value,
    ])

    return {
        "ai_summary": ai_summary,
        "summary_problem": summary_problem,
        "summary_method": summary_method,
        "summary_conclusion": summary_conclusion,
        "summary_value": summary_value,
        "keywords": extract_keywords(title, abstract_text, introduction_text),
    }


def _pick_sentence(sentences: list[str], keywords: list[str], fallback_index: int) -> str:
    lowered_keywords = [keyword.lower() for keyword in keywords]
    for sentence in sentences:
        lowered_sentence = sentence.lower()
        if any(keyword in lowered_sentence for keyword in lowered_keywords):
            return sentence
    if not sentences:
        return ""
    if fallback_index < 0:
        return sentences[fallback_index]
    return sentences[min(fallback_index, len(sentences) - 1)]


def _wrap_reading_note(label: str, content: str) -> str:
    normalized_content = normalize_whitespace(content)
    if not normalized_content:
        return f"{label}：当前论文文本不足，尚无法稳定提炼。"
    return f"{label}：{normalized_content}"


def _build_reading_value(title: str | None, overview_sentence: str, method_sentence: str) -> str:
    key_phrase = normalize_whitespace(method_sentence or overview_sentence)
    if not key_phrase:
        return "阅读价值：适合用来建立该方向的基础问题背景。"
    if title:
        return f"阅读价值：适合把《{title}》作为该主题的快速切入口，并结合原文进一步核对细节。"
    return f"阅读价值：适合围绕“{key_phrase[:36]}”建立后续精读和对比阅读清单。"
