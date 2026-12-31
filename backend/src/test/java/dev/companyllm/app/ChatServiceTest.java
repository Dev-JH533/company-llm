package dev.companyllm.app;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import reactor.core.publisher.Flux;

import dev.companyllm.app.ChatService.Sources;
import dev.companyllm.app.ChatService.Token;
import dev.companyllm.retrieval.RetrievedChunk;

import static org.assertj.core.api.Assertions.assertThat;

class ChatServiceTest {

	private static final List<RetrievedChunk> SOURCES = List
		.of(new RetrievedChunk(1, "취업규칙", LocalDate.of(2026, 1, 1), "제21조", "연차유급휴가", "본문"));

	@Test
	void sourcesFollowTokens() {
		assertThat(ChatService.withSources(Flux.just("15일", "입니다."), SOURCES).collectList().block())
			.containsExactly(new Token("15일"), new Token("입니다."), new Sources(SOURCES));
	}

	@Test
	void sourcesAreEmptyWhenAnswerIsNotFound() {
		assertThat(ChatService.withSources(Flux.just("규정에서 찾을 ", "수 없습니다."), SOURCES).blockLast())
			.isEqualTo(new Sources(List.of()));
	}

}
