from __future__ import annotations

from pydantic import BaseModel, Field


class ParsePdfRequest(BaseModel):
    file_path: str


class ReferenceItem(BaseModel):
    raw_reference: str
    ref_title: str | None = None
    ref_authors: str | None = None
    ref_year: int | None = None


class ChunkItem(BaseModel):
    section_title: str | None = None
    page_no: int | None = None
    chunk_text: str
    embedding_id: str


class SummaryRequest(BaseModel):
    title: str | None = None
    abstract_text: str | None = None
    introduction_text: str | None = None


class SummaryResponse(BaseModel):
    ai_summary: str
    summary_problem: str
    summary_method: str
    summary_conclusion: str
    summary_value: str
    keywords: list[str] = Field(default_factory=list)


class ParsePdfResponse(SummaryResponse):
    title: str
    authors: list[str] = Field(default_factory=list)
    publication_year: int | None = None
    venue: str | None = None
    abstract_text: str | None = None
    references: list[ReferenceItem] = Field(default_factory=list)
    chunks: list[ChunkItem] = Field(default_factory=list)


class RagChunk(BaseModel):
    paper_id: int
    paper_title: str
    section_title: str | None = None
    page_no: int | None = None
    chunk_text: str


class RagQueryRequest(BaseModel):
    question: str
    scope: str
    chunks: list[RagChunk] = Field(default_factory=list)


class RagEvidence(BaseModel):
    paper_id: int
    paper_title: str
    section_title: str | None = None
    page_no: int | None = None
    excerpt: str
    score: float


class RagQueryResponse(BaseModel):
    answer: str
    evidences: list[RagEvidence] = Field(default_factory=list)
