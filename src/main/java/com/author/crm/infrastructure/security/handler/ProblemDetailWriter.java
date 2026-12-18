package com.author.crm.infrastructure.security.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

final class ProblemDetailWriter {
    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();
    private static final String TRANSACTION_ID_KEY = "transactionId";
    private static final String RESPONSE_MESSAGE_ATTRIBUTE = "restResponseMessage";

    private ProblemDetailWriter() {
    }

    static void write(HttpServletRequest request,
                      HttpServletResponse response,
                      HttpStatus status,
                      String detail) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setInstance(URI.create(request.getRequestURI()));

        String transactionId = MDC.get(TRANSACTION_ID_KEY);

        if (transactionId != null) {
            problem.setProperty(TRANSACTION_ID_KEY, transactionId);
        }

        request.setAttribute(RESPONSE_MESSAGE_ATTRIBUTE, detail);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        JSON_MAPPER.writeValue(response.getWriter(), problem);
    }
}
