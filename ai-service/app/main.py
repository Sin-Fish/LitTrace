from __future__ import annotations

from fastapi import FastAPI, HTTPException

from .models import (
    ParsePdfRequest,
    ParsePdfResponse,
    RagQueryRequest,
    RagQueryResponse,
    SummaryRequest,
    SummaryResponse,
)
from .services.pdf_parser import parse_pdf_document
from .services.rag_service import run_rag
from .services.summarizer import build_summary


app = FastAPI(
    title="LitTrace AI Service",
    version="0.1.0",
    description="为文脉（LitTrace）提供 PDF 解析、摘要生成与证据驱动问答能力。",
)


@app.get("/ai/health")
def health_check() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/ai/parse-pdf", response_model=ParsePdfResponse)
def parse_pdf(request: ParsePdfRequest) -> ParsePdfResponse:
    try:
        parsed_payload = parse_pdf_document(request.file_path)
        return ParsePdfResponse(**parsed_payload)
    except FileNotFoundError as exception:
        raise HTTPException(status_code=404, detail=str(exception)) from exception
    except Exception as exception:
        raise HTTPException(status_code=500, detail=f"PDF 解析失败：{exception}") from exception


@app.post("/ai/summarize", response_model=SummaryResponse)
def summarize(request: SummaryRequest) -> SummaryResponse:
    summary_payload = build_summary(request.title, request.abstract_text, request.introduction_text)
    return SummaryResponse(**summary_payload)


@app.post("/ai/rag-query", response_model=RagQueryResponse)
def rag_query(request: RagQueryRequest) -> RagQueryResponse:
    response_payload = run_rag(request.question, request.scope, request.chunks)
    return RagQueryResponse(**response_payload)
