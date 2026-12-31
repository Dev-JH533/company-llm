package dev.companyllm.retrieval;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedSet;

/**
 * 벡터 검색 결과를 우선 넣고 마지막 한 자리는 키워드 검색에 준다. 같은 비중으로 합치면 일상어 질문에서 키워드 검색의 잘못된 순위가 정답을
 * 밀어냈다(eval/questions.json의 경조휴가 질문).
 */
final class ResultMerger {

	private ResultMerger() {
	}

	static List<Long> merge(int limit, List<Long> byVector, List<Long> byKeyword) {
		SequencedSet<Long> merged = new LinkedHashSet<>();
		byVector.stream().limit(Math.max(1, limit - 1)).forEach(merged::add);
		byKeyword.stream().filter((id) -> !merged.contains(id)).findFirst().ifPresent(merged::add);
		merged.addAll(byVector);
		merged.addAll(byKeyword);
		return merged.stream().limit(limit).toList();
	}

}
