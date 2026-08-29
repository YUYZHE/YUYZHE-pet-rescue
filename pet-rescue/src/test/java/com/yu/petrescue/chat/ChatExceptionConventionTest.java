package com.yu.petrescue.chat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChatExceptionConventionTest {

    @Test
    void chatModuleUsesModuleErrorCodesInsteadOfAdHocExceptions() throws IOException {
        List<Path> files = Files.walk(Path.of("src/main/java/com/yu/petrescue/chat"))
                .filter(Files::isRegularFile)
                .filter(path -> path.toString().endsWith(".java"))
                .toList();

        for (Path file : files) {
            String source = Files.readString(file);
            assertThat(source)
                    .as(file.toString())
                    .doesNotContain("invalidParamException", "throw new IllegalArgumentException");
        }

        String wsInterceptor = Files.readString(Path.of("src/main/java/com/yu/petrescue/config/WebSocketAuthChannelInterceptor.java"));
        assertThat(wsInterceptor)
                .doesNotContain("throw new IllegalArgumentException")
                .contains("ChatErrorCodeConstants");
    }

    @Test
    void chatModuleDefinesDedicatedErrorCodeSegment() throws IOException {
        String constants = Files.readString(Path.of("src/main/java/com/yu/petrescue/chat/enums/ChatErrorCodeConstants.java"));

        assertThat(constants)
                .contains("4000-4099")
                .contains("CHAT_SESSION_NOT_FOUND")
                .contains("CHAT_WEBSOCKET_UNAUTHORIZED");
    }
}
