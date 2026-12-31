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
import dev.companyllm.app.ChatService.AnswerPart;
import dev.companyllm.app.ChatService.Sources;
import dev.companyllm.app.ChatService.Token;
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
		assertThat(ask(Flux.just(new Token("15일"), new Token("입니다."), new Sources(SOURCES)))).containsSubsequence("15일",
				"event:sources", "제21조");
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

	private String ask(Flux<AnswerPart> parts) throws Exception {
		given(this.chat.ask("질문")).willReturn(parts);
		MvcResult result = this.mvc
			.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content("{\"question\":\"질문\"}"))
			.andReturn();
		return this.mvc.perform(asyncDispatch(result))
			.andReturn()
			.getResponse()
			.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
	}

}
