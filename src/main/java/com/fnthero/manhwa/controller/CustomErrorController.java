package com.fnthero.manhwa.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.ErrorAttributes;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.context.request.ServletWebRequest;

import java.util.Map;

@Controller
@RequiredArgsConstructor
public class CustomErrorController implements ErrorController {
    private final ErrorAttributes errorAttributes;

    @RequestMapping("/error")
    public Object redirectRoot(HttpServletRequest request) {
        Object originalUri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        String uri = originalUri != null ? originalUri.toString() : request.getRequestURI();

        // /api로 시작하는 요청은 오류 상태를 반환
        if (uri != null && uri.startsWith("/api")) {
            return handleApiError(request);
        }

        return "index.html";
    }

    @ResponseBody
    private ResponseEntity<String> handleApiError(HttpServletRequest request) {
        Map<String, Object> errorAttributes = getErrorAttributes(request);
        Object statusObj = errorAttributes.get("status");
        int statusCode = statusObj instanceof Integer ? (Integer) statusObj : HttpStatus.INTERNAL_SERVER_ERROR.value();
        HttpStatus status = HttpStatus.resolve(statusCode);
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }

        String errorMessage = "Error: " + errorAttributes.get("error") +
                ", Status: " + statusCode +
                ", Message: " + errorAttributes.get("message");
        return ResponseEntity.status(status).body(errorMessage);
    }

    private Map<String, Object> getErrorAttributes(HttpServletRequest request) {
        // ErrorAttributeOptions 객체 생성
        ErrorAttributeOptions options = ErrorAttributeOptions.of(ErrorAttributeOptions.Include.MESSAGE,
                ErrorAttributeOptions.Include.EXCEPTION, ErrorAttributeOptions.Include.STACK_TRACE);

        // ErrorAttributes 인터페이스를 통해 오류 속성을 가져옴
        return errorAttributes.getErrorAttributes(new ServletWebRequest(request), options);
    }
}
