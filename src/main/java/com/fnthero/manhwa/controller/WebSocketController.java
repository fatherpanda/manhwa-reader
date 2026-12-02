package com.fnthero.manhwa.controller;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
public class WebSocketController {

  @MessageMapping("/file-processing")
  @SendTo("/topic/file-processing")
  public String processFile(String message) {
    return message;
  }

  @MessageMapping("/connect")
  @SendTo("/topic/file-processing")
  public String handleConnect() {
    return "WebSocket connection established";
  }
}