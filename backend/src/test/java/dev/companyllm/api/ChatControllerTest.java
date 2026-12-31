package dev.companyllm.api;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import reactor.core.publisher.Flux;

import dev.companyllm.app.ChatService;
import dev.companyllm.app.ChatService.Answer;
import dev.companyllm.retrieval.RetrievedChunk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

	private static final List<RetrievedChunk> SOURCES = List
		.of(new RetrievedChunk(1, "취업규칙", LocalDate.of(2026, 1, 1), "제21조", "연차유급휴가", "본문"));

	@Autowired
	MockMvc mvc;

	@MockitoBean
	ChatService chat;

	@Test
	void sourcesFollowAnswer() throws Exception {
		assertThat(ask(Flux.just("15일", "입니다."))).containsSubsequence("15일", "event:sources", "제21조");
	}

	@Test
	void sourcesAreHiddenWhenAnswerIsNotFound() throws Exception {
		assertThat(ask(Flux.just("규정에서 찾을 ", "수 없습니다."))).contains("event:sources").doesNotContain("제21조");
	}

	@Test
	void failureEndsWithErrorEvent() throws Exception {
		assertThat(ask(Flux.error(new IllegalStateException("연결 실패")))).contains("event:error", "Ollama")
			.doesNotContain("연결 실패");
	}

	@Test
	void blankQuestionIs400() throws Exception {
		this.mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\" \"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("질문을 입력하세요."));
	}

	private String ask(Flux<String> tokens) throws Exception {
		given(this.chat.ask("질문")).willReturn(new Answer(SOURCES, tokens));
		MvcResult result = this.mvc
			.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"질문\"}"))
			.andReturn();
		return this.mvc.perform(asyncDispatch(result))
			.andReturn()
			.getResponse()
			.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
	}

}
