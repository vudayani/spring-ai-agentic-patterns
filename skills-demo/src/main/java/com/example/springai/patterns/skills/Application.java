package com.example.springai.patterns.skills;

import java.io.IOException;
import java.util.List;

import org.springaicommunity.agent.tools.FileSystemTools;
import org.springaicommunity.agent.tools.ShellTools;
import org.springaicommunity.agent.tools.SkillsTool;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.Resource;

@SpringBootApplication
public class Application {

	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

	@Bean
	CommandLineRunner commandLineRunner(ChatClient.Builder chatClientBuilder,
			@Value("${agent.skills.dirs:Unknown}") List<Resource> agentSkillsDirs) throws IOException {

		return args -> {

			ChatClient chatClient = chatClientBuilder // @formatter:off
				.defaultSystem("Always use the available skills to assist the user in their requests.")

				.defaultTools(
					// Skills tool
					SkillsTool.builder().addSkillsResources(agentSkillsDirs).build(),

					// Bash execution tool
					ShellTools.builder()
					// .allowedCommands(List.of("ls", "pwd", "cat"))
					.build(),
					
					// Read, Write and Edit files tool
					FileSystemTools.builder()
					// .allowedPaths("/safe/workspace")
    				.readOnly(true).build()
				)
				
				.defaultAdvisors(
					// Custom logging advisor
					MyLoggingAdvisor.builder()
						.showAvailableTools(false)
						.showSystemMessage(false)
						.build())
				.build();
				// @formatter:on

			var answer = chatClient
				.prompt("""
						Please review the code in src/main/java/com/example/springai/patterns/skills/Application.java 
						for security issues, best practices, and company standards.
						""")
				.call()
				.content();

			System.out.println("The Answer: \n" + answer);
		};

	}

}
