package dev.companyllm.ingest;

/** 검색 단위. 긴 조는 여러 개로 나뉘며 조 번호와 제목은 같다. */
public record Article(String no, String title, String content) {
}
