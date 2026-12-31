package dev.companyllm.api;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Flux;

import dev.companyllm.app.ChatService;
import dev.companyllm.app.ChatService.Answer;
import dev.companyllm.retrieval.RetrievedChunk;

@RestController
@RequestMapping("/api")
public class ChatController {

	private static final Logger log = LoggerFactory.getLogger(ChatController.class);

	private final ChatService chat;

	public ChatController(ChatService chat) {
		this.chat = chat;
	}

	/** token 이벤트 여러 개 뒤에 sources 이벤트를 하나 보낸다. 도중에 실패하면 error 이벤트로 끝난다. */
	@PostMapping(path = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	Flux<ServerSentEvent<Object>> ask(@Valid @RequestBody Question request) {
		Answer answer = this.chat.ask(request.question());
		StringBuilder text = new StringBuilder();
		Flux<ServerSentEvent<Object>> tokens = answer.tokens()
			.doOnNext(text::append)
			.map((t) -> event("token", new Token(t)));
		Flux<ServerSentEvent<Object>> sources = Flux.defer(() -> Flux
			.just(event("sources", ChatService.isNotFound(text.toString()) ? List.of() : answer.sources())));
		return tokens.concatWith(sources).onErrorResume((e) -> {
			log.error("답변 생성 실패", e);
			return Flux.just(event("error", new Failure("답변을 만들지 못했습니다. Ollama가 실행 중인지 확인하세요.")));
		});
	}

	/** 모델을 부르지 않고 검색 결과만 확인한다. 검색 품질 평가에 쓴다. */
	@PostMapping("/search")
	List<RetrievedChunk> search(@Valid @RequestBody Question request) {
		return this.chat.search(request.question());
	}

	private static ServerSentEvent<Object> event(String name, Object data) {
		return ServerSentEvent.builder(data).event(name).build();
	}

	record Question(
			@NotBlank(message = "질문을 입력하세요.") @Size(max = 500, message = "질문은 500자까지 입력할 수 있습니다.") String question) {
	}

	record Token(String text) {
	}

	record Failure(String detail) {
	}

}
