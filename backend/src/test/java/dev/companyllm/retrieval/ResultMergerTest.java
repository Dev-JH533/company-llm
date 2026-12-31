package dev.companyllm.retrieval;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResultMergerTest {

	@Test
	void lastSlotGoesToBestNewKeywordResult() {
		assertThat(ResultMerger.merge(3, List.of(1L, 2L, 3L), List.of(1L, 9L, 8L))).containsExactly(1L, 2L, 9L);
	}

	@Test
	void vectorResultsFillSlotWhenKeywordFindsNothingNew() {
		assertThat(ResultMerger.merge(3, List.of(1L, 2L, 3L), List.of(2L))).containsExactly(1L, 2L, 3L);
	}

	@Test
	void singleSlotUsesVectorResult() {
		assertThat(ResultMerger.merge(1, List.of(1L), List.of(9L))).containsExactly(1L);
	}

}
