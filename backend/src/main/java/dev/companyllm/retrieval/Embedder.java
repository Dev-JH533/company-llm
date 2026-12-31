package dev.companyllm.retrieval;

import java.util.Arrays;
import java.util.List;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Component;

/** 텍스트를 pgvector 문자열 표현('[0.1,0.2]')으로 바꾼다. */
@Component
public class Embedder {

	private final EmbeddingModel model;

	public Embedder(EmbeddingModel model) {
		this.model = model;
	}

	public List<String> embed(List<String> texts) {
		return this.model.embed(texts).stream().map(Arrays::toString).toList();
	}

}
