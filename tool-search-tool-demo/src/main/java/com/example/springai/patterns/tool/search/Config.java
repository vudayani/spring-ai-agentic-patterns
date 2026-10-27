package com.example.springai.patterns.tool.search;

import org.springframework.ai.tool.toolsearch.ToolIndex;
import org.springframework.ai.tool.toolsearch.index.lucene.LuceneToolIndex;
import org.springframework.ai.tool.toolsearch.index.regex.RegexToolIndex;
import org.springframework.ai.tool.toolsearch.index.vectorstore.VectorToolIndex;
// import org.springframework.ai.embedding.EmbeddingModel;
// import org.springframework.ai.vectorstore.SimpleVectorStore;
// import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Config {

	@Bean
	ToolIndex luceneToolIndex() {
		return new LuceneToolIndex(0.4f);
	}

	// @Bean
	// ToolIndex regexToolIndex() {
	// 	return new RegexToolIndex();
	// }

	// @Bean
	// VectorStore vectorStore(EmbeddingModel embeddingModel) {
	// 	return SimpleVectorStore.builder(embeddingModel).build();
	// }
	//
	// @Bean
	// ToolIndex vectorToolIndex(VectorStore vectorStore) {
	// 	return new VectorToolIndex(vectorStore);
	// }

}
